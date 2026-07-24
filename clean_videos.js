const fs = require('fs');
const path = require('path');

function findAndDeleteVideos(dir) {
    if (!fs.existsSync(dir)) return;
    const files = fs.readdirSync(dir);
    for (const file of files) {
        const fullPath = path.join(dir, file);
        if (fs.statSync(fullPath).isDirectory()) {
            if (file !== 'node_modules' && file !== '.git' && file !== '.dart_tool') {
                findAndDeleteVideos(fullPath);
            }
        } else {
            if (file.endsWith('.mp4') || file.endsWith('.m4a') || file.endsWith('.zip')) {
                console.log('Deleting large file:', fullPath);
                fs.unlinkSync(fullPath);
            }
        }
    }
}

findAndDeleteVideos(__dirname);
console.log('Done cleaning up large video files! Your workspace is now clean.');
