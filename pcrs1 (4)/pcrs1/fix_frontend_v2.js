const fs = require('fs');
const path = 'C:/Users/Lenovo/Desktop/pcrs-frontend/pcrs-frontend/src/pages/CaseDetails.tsx';

try {
    let content = fs.readFileSync(path, 'utf8');
    
    // Fix 1: Improve Case Finding Logic (Match by Case Number too)
    const oldFind = `          caseData = allCasesRes.data.find((c: any) =>
            String(c.caseId || c.case_id) === String(effectiveId)
          );`;
    
    const newFind = `          caseData = allCasesRes.data.find((c: any) => {
            const idStr = String(c.caseId || c.case_id);
            const numStr = String(c.caseNumber || c.case_number);
            const searchStr = String(effectiveId);
            const searchNum = searchStr.replace(/^C-/i, '').replace(/^PCRS-/i, '');
            return idStr === searchStr || numStr === searchNum || numStr === searchStr;
          });`;
          
    if (content.includes(oldFind)) {
        content = content.replace(oldFind, newFind);
        console.log('Successfully updated case finding logic.');
    } else {
        console.log('Could not find exact match for case finding logic. Skipping or already patched.');
        // Fallback for slightly formatted code or if previously patched
        const fallbackOld = `caseData = allCasesRes.data.find((c: any) => String(c.caseId || c.case_id) === String(effectiveId));`;
         if (content.includes(fallbackOld)) {
            content = content.replace(fallbackOld, newFind);
             console.log('Successfully updated case finding logic (fallback match).');
         }
    }

    // Fix 2: Use Correct ID for PUT Request (Avoid 404)
    // We search for the specific api.put line
    const oldPut = 'await api.put(`/cases/${effectiveId}`, {';
    const newPut = 'const submitId = formData.caseId || effectiveId;\n      await api.put(`/cases/${submitId}`, {';
    
    if (content.includes(oldPut)) {
        content = content.replace(oldPut, newPut);
        console.log('Successfully updated PUT request to use resolved ID.');
    } else {
        console.log('Could not find PUT request line. Skipping or already patched.');
    }

    fs.writeFileSync(path, content, 'utf8');
    console.log('CaseDetails.tsx updated successfully.');

} catch (err) {
    console.error('Error updating file:', err);
}
