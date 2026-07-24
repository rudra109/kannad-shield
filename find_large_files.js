const fs = require('fs');
const path = require('path');

function findLargeFiles(dir, minSizeMB = 1) {
    if (!fs.existsSync(dir)) return;
    const files = fs.readdirSync(dir);
    for (const file of files) {
        const fullPath = path.join(dir, file);
        try {
            const stats = fs.statSync(fullPath);
            if (stats.isDirectory()) {
                if (file !== 'node_modules' && file !== '.git' && file !== '.dart_tool' && file !== 'build') {
                    findLargeFiles(fullPath, minSizeMB);
                }
            } else {
                const sizeMB = stats.size / (1024 * 1024);
                if (sizeMB >= minSizeMB) {
                    console.log(`Large file found: ${sizeMB.toFixed(2)} MB - ${fullPath}`);
                }
            }
        } catch (e) {
            // ignore
        }
    }
}

console.log('Searching for files larger than 1MB...');
findLargeFiles(__dirname);
console.log('Done.');
