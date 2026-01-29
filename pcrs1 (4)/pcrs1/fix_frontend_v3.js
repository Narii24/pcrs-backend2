const fs = require('fs');
const path = 'C:/Users/Lenovo/Desktop/pcrs-frontend/pcrs-frontend/src/pages/CaseDetails.tsx';

try {
    let content = fs.readFileSync(path, 'utf8');
    
    // Fix 1: Improve Case Finding Logic (Regex approach)
    // Matches:
    // caseData = allCasesRes.data.find((c: any) =>
    //   String(c.caseId || c.case_id) === String(effectiveId)
    // );
    const regexFind = /caseData\s*=\s*allCasesRes\.data\.find\(\(c:\s*any\)\s*=>\s*[\r\n\s]*String\(c\.caseId\s*\|\|\s*c\.case_id\)\s*===\s*String\(effectiveId\)[\r\n\s]*\);/g;
    
    const newFind = `caseData = allCasesRes.data.find((c: any) => {
            const idStr = String(c.caseId || c.case_id);
            const numStr = String(c.caseNumber || c.case_number);
            const searchStr = String(effectiveId);
            const searchNum = searchStr.replace(/^C-/i, '').replace(/^PCRS-/i, '');
            return idStr === searchStr || numStr === searchNum || numStr === searchStr;
          });`;

    if (regexFind.test(content)) {
        content = content.replace(regexFind, newFind);
        console.log('Successfully updated case finding logic (via Regex).');
    } else {
        console.log('Could not find case finding logic via Regex. Dumping snippet for debug:');
        const snippetIndex = content.indexOf('allCasesRes.data.find');
        if (snippetIndex !== -1) {
            console.log(content.substring(snippetIndex, snippetIndex + 200));
        } else {
            console.log('Could not even find "allCasesRes.data.find"');
        }
    }

    fs.writeFileSync(path, content, 'utf8');
    console.log('CaseDetails.tsx updated successfully.');

} catch (err) {
    console.error('Error updating file:', err);
}
