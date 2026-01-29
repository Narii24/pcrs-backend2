const fs = require('fs');
const path = 'C:\\Users\\Lenovo\\Desktop\\pcrs-frontend\\pcrs-frontend\\src\\pages\\CaseDetails.tsx';

try {
  if (!fs.existsSync(path)) {
    console.error("File does not exist:", path);
    process.exit(1);
  }

  let content = fs.readFileSync(path, 'utf8');
  console.log("File length:", content.length);
  
  const searchStr = 'Parties fetching skipped';
  const index = content.indexOf(searchStr);
  
  if (index === -1) {
    console.error("Could not find string:", searchStr);
    // Print snippet to debug
    // console.log("Snippet:", content.substring(0, 500));
  } else {
    console.log("Found string at index:", index);
    // Print context to verify
    // console.log("Context:", content.substring(index - 50, index + 100));
    
    // Now try to do the replacement
    const startComment = "// NOTE: Temporarily disabled";
    const startIndex = content.lastIndexOf(startComment, index);
    
    const endMarker = "} catch (partiesErr) {";
    const endIndex = content.indexOf(endMarker, index);
    
    if (startIndex !== -1 && endIndex !== -1) {
        // Construct replacement
       const newCode = `      // Fetch parties (Re-enabled by Trae AI)
      try {
        console.log("Fetching parties for case:", effectiveId);
        
        // Try to fetch parties by caseId first
        let partiesData: any[] = [];
        try {
          const partiesByCaseRes = await api.get(
            \`/parties?caseId=\${effectiveId}\`
          );
          console.log("Parties by Case API Response:", partiesByCaseRes.data);
          if (Array.isArray(partiesByCaseRes.data)) {
            partiesData = partiesByCaseRes.data;
          }
        } catch (byCaseErr: any) {
           console.error("Failed to fetch parties:", byCaseErr);
        }
        setEditableParties(partiesData);
        setOriginalParties(partiesData);
      `;
      
       const before = content.substring(0, startIndex);
       const after = content.substring(endIndex); 
       
       const finalContent = before + newCode + after;
       
       fs.writeFileSync(path, finalContent, 'utf8');
       console.log('Successfully updated CaseDetails.tsx');
    } else {
        console.log("Markers not found.");
        console.log("Start marker index:", startIndex);
        console.log("End marker index:", endIndex);
    }
  }

} catch (err) {
  console.error('Error:', err);
}
