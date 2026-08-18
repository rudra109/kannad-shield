const http = require('http');
const req = http.request('http://localhost:8888/api/evidence/a162f519-756c-40f0-ae45-e688b522167c', {
  method: 'POST',
  headers: { 'Content-Type': 'multipart/form-data; boundary=---BOUNDARY' }
}, (res) => {
  res.on('data', d => process.stdout.write(d));
});
req.write('-----BOUNDARY\r\nContent-Disposition: form-data; name=\"file\"; filename=\"test.txt\"\r\n\r\nhello\r\n-----BOUNDARY\r\nContent-Disposition: form-data; name=\"extraField\"\r\n\r\nextraValue\r\n-----BOUNDARY--\r\n');
req.end();
