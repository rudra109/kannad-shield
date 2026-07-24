// Computes the password_hash for the Android demo user seed
const crypto = require('crypto');
const hash = crypto.createHash('sha256').update('dummy_password_123change_me_to_a_long_random_string_min_32_chars').digest('hex');
console.log(hash);
