import os
import io
import uuid
import json
import base64
import tempfile
import cv2
import httpx
from fastapi import APIRouter, Depends, HTTPException
import asyncpg
from evidence import get_pool, get_minio_client, BUCKET

router = APIRouter(prefix="/api/police", tags=["AI Analysis"])

OPENROUTER_API_KEY = os.getenv("OPENROUTER_API_KEY")
OPENROUTER_URL = "https://openrouter.ai/api/v1/chat/completions"
# Using OpenRouter's smart free router which automatically selects an available free model
MODEL_ID = "openrouter/free"

def extract_frames(video_bytes, num_frames=5):
    """Extracts evenly spaced frames from a video byte array and returns base64 JPEGs."""
    # Write to temp file because cv2 needs a file path
    frames = []
    with tempfile.NamedTemporaryFile(delete=False, suffix=".mp4") as tmp:
        tmp.write(video_bytes)
        tmp_path = tmp.name

    try:
        cap = cv2.VideoCapture(tmp_path)
        total_frames = int(cap.get(cv2.CAP_PROP_FRAME_COUNT))
        if total_frames <= 0:
            return frames
            
        if num_frames == 1:
            # If requesting just one frame, get the middle frame to avoid black starting frames
            step = total_frames
            start_i = 0
            # we will just override the logic below
            frame_idxs = [total_frames // 2]
        else:
            step = max(1, total_frames // num_frames)
            frame_idxs = [i * step for i in range(num_frames)]
        
        for frame_idx in frame_idxs:
            if frame_idx >= total_frames:
                break
            cap.set(cv2.CAP_PROP_POS_FRAMES, frame_idx)
            ret, frame = cap.read()
            if ret:
                # Resize to max 512px on longest side to save bandwidth
                h, w = frame.shape[:2]
                max_dim = 512
                if max(h, w) > max_dim:
                    scale = max_dim / max(h, w)
                    frame = cv2.resize(frame, (int(w * scale), int(h * scale)))
                
                # Convert to JPEG base64
                _, buffer = cv2.imencode('.jpg', frame, [cv2.IMWRITE_JPEG_QUALITY, 80])
                b64 = base64.b64encode(buffer).decode('utf-8')
                frames.append(f"data:image/jpeg;base64,{b64}")
        cap.release()
    finally:
        if os.path.exists(tmp_path):
            os.remove(tmp_path)
            
    return frames

@router.post("/analyze/{incident_id}")
async def analyze_incident(
    incident_id: str,
    pool: asyncpg.Pool = Depends(get_pool)
):
    if not OPENROUTER_API_KEY:
        raise HTTPException(status_code=500, detail="OPENROUTER_API_KEY is not set on the server")
        
    # Fetch all evidence for this incident
    rows = await pool.fetch(
        "SELECT id, file_ref, metadata_json FROM evidence WHERE incident_id=$1 ORDER BY ntp_timestamp ASC",
        uuid.UUID(incident_id)
    )
    
    if not rows:
        raise HTTPException(status_code=404, detail="No evidence found for this incident")
        
    minio = get_minio_client()
    
    video_frames = []
    metadata_text = ""
    
    for row in rows:
        file_ref = row["file_ref"]
        # Download from MinIO
        try:
            obj = minio.get_object(Bucket=BUCKET, Key=file_ref)
            content = obj.read()
            
            if file_ref.endswith(".mp4"):
                # Extract only a SINGLE frame from the first video found
                if not video_frames:
                    video_frames = extract_frames(content, num_frames=1)
            elif file_ref.endswith(".json"):
                # Append metadata
                try:
                    data = json.loads(content.decode("utf-8"))
                    metadata_text += json.dumps(data, indent=2) + "\n\n"
                except:
                    pass
        except Exception as e:
            print(f"Failed to fetch {file_ref}: {e}")
            
    # Build prompt for OpenRouter
    system_prompt = """You are a highly advanced law enforcement AI. Analyze the provided emergency SOS data (extracted video frames and JSON metadata from the victim's device).
Your goal is to assess the threat level, identify weapons, determine the context, and extract actionable intelligence.
Respond ONLY with a valid JSON object matching this exact schema:
{
  "risk_score": <int 0-100>,
  "confidence": <float 0.0-1.0>,
  "flag_for_review": <boolean>,
  "features": {
    "threat_detected": <boolean>,
    "weapons": [<list of weapons seen or inferred>],
    "context": "<brief 1-sentence description of the scene>",
    "victim_state": "<brief description of victim status based on metadata or video>",
    "recommendation": "<brief action item for police>"
}
CRITICAL INSTRUCTION: Output ONLY the raw JSON object. Do not include markdown formatting (like ```json), do not include a preamble, and do not include any explanations. Just the JSON object.
"""

    user_content = [{"type": "text", "text": f"Device Metadata:\n{metadata_text if metadata_text else 'None provided.'}"}]
    for b64_img in video_frames:
        user_content.append({
            "type": "image_url",
            "image_url": {"url": b64_img}
        })

    payload = {
        "model": MODEL_ID,
        "messages": [
            {"role": "system", "content": system_prompt},
            {"role": "user", "content": user_content}
        ]
    }
    
    headers = {
        "Authorization": f"Bearer {OPENROUTER_API_KEY}",
        "HTTP-Referer": "http://localhost:3000",
        "X-Title": "Kanad SHIELD"
    }
    
    try:
        async with httpx.AsyncClient(timeout=60.0) as client:
            resp = await client.post(OPENROUTER_URL, json=payload, headers=headers)
            resp.raise_for_status()
            data = resp.json()
            
            # Extract JSON from OpenRouter
            content = data["choices"][0]["message"]["content"].strip()
            if content.startswith("```json"):
                content = content[7:-3].strip()
            elif content.startswith("```"):
                content = content[3:-3].strip()
                
            try:
                result = json.loads(content)
            except json.JSONDecodeError:
                # Fallback if the response is completely messed up
                print(f"Failed to parse JSON: {content}")
                result = {
                    "risk_score": 50,
                    "confidence": 0.5,
                    "flag_for_review": True,
                    "features": {
                        "threat_detected": True,
                        "weapons": [],
                        "context": f"Failed to parse AI response. Raw output: {content[:150]}...",
                        "victim_state": "Unknown",
                        "recommendation": "Manual review required"
                    }
                }
            
            # Save to database
            from main import save_ai_score
            await save_ai_score(
                db=pool,
                module="sos_video_analysis",
                target_type="incident",
                target_ref=incident_id,
                incident_id=incident_id,
                result=result
            )
            
            return {"status": "success", "analysis": result}
            
    except Exception as e:
        error_details = str(e)
        try:
            error_details = resp.text
        except:
            pass
        print(f"AI Analysis Failed: {error_details}")
        raise HTTPException(status_code=500, detail=f"AI Engine Error: {error_details}")
