
const data = $.NSString.stringWithContentsOfFileEncodingError('scratch/test_landing.html_0.js', $.NSUTF8StringEncoding, null);
try {
    eval('function __mario_syntax_check__() { ' + data.js + ' }');
    console.log('landing.html script 0 VALID');
} catch (e) {
    console.log('landing.html script 0 ERROR: ' + e.message);
}
