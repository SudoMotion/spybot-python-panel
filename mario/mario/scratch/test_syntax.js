
const fs = $.NSFileManager.defaultManager;
const data = $.NSString.stringWithContentsOfFileEncodingError('scratch/script_0.js', $.NSUTF8StringEncoding, null);
try {
    eval('function __mario_syntax_check__() { ' + data.js + ' }');
    console.log('JAVASCRIPT_SYNTAX_VALID');
} catch (e) {
    console.log('SYNTAX_ERROR: ' + e.message);
}
