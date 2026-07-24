package com.cybersafety.guardian.core;
import java.net.URI;
import java.util.*;

public final class RiskEngine {
    private RiskEngine(){}
    public static Result scanUrl(String raw){
        int score=8;List<String> reasons=new ArrayList<>();String s=raw==null?"":raw.toLowerCase(Locale.ROOT).trim();
        if(s.contains("login")||s.contains("verify")||s.contains("update-account")){score+=28;reasons.add("Account-verification wording");}
        if(s.contains("bit.ly")||s.contains("tinyurl")||s.contains("t.co")){score+=22;reasons.add("Shortened destination hides the real domain");}
        if(s.contains("free")||s.contains("prize")||s.contains("urgent")||s.contains("kyc")){score+=18;reasons.add("Urgency or reward language");}
        if(s.matches(".*\\d{1,3}(\\.\\d{1,3}){3}.*")){score+=28;reasons.add("Raw IP address used instead of a normal domain");}
        try{URI u=new URI(s.startsWith("http")?s:"https://"+s);String host=u.getHost();if(host!=null&&host.split("\\.").length>4){score+=15;reasons.add("Unusually complex subdomain");}}catch(Exception e){score+=25;reasons.add("Malformed or ambiguous URL");}
        if(!s.startsWith("https://")){score+=10;reasons.add("Connection is not explicitly HTTPS");}
        score=Math.min(98,score);if(reasons.isEmpty())reasons.add("No major lexical warning found; still verify the sender and domain");
        return new Result(score,score>=70?"High risk":score>=40?"Caution":"Low risk",reasons);
    }
    public static Result scanProfile(String text){
        String s=text==null?"":text.toLowerCase(Locale.ROOT);int score=15;List<String> r=new ArrayList<>();
        if(s.contains("new")||s.contains("0 posts")){score+=25;r.add("Very new or empty profile");}
        if(s.contains("money")||s.contains("gift")||s.contains("investment")){score+=22;r.add("Financial solicitation signals");}
        if(s.contains("private chat")||s.contains("whatsapp")||s.contains("telegram")){score+=18;r.add("Attempts to move conversation off-platform");}
        if(s.contains("celebrity")||s.contains("official")){score+=12;r.add("Impersonation-style identity claim");}
        if(r.isEmpty())r.add("Limited public indicators; human verification is still required");
        return new Result(Math.min(95,score),score>=65?"High indicators":score>=35?"Review carefully":"Few indicators",r);
    }
    public static Result harassment(String text){
        String s=text==null?"":text.toLowerCase(Locale.ROOT);int score=5;List<String> r=new ArrayList<>();
        String[] threats={"kill","hurt","find you","leak","expose","blackmail","मार","जान से","તને મારી"};
        String[] abuse={"idiot","stupid","ugly","shut up","abuse","hate"};
        for(String x:threats)if(s.contains(x)){score+=28;r.add("Threat or coercion phrase detected: "+x);}
        for(String x:abuse)if(s.contains(x)){score+=12;r.add("Harassing language detected: "+x);}
        if(s.length()>400){score+=8;r.add("Sustained message pattern");}
        if(r.isEmpty())r.add("No high-risk keyword match; context should still be reviewed");
        return new Result(Math.min(99,score),score>=70?"Severe escalation":score>=35?"Concerning":"Low detected severity",r);
    }
    public static final class Result{
        public final int score;public final String label;public final List<String> reasons;
        public Result(int score,String label,List<String> reasons){this.score=score;this.label=label;this.reasons=reasons;}
    }
}
