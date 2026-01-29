const fs = require('fs');
const path = 'C:\\Users\\Lenovo\\Desktop\\pcrs-frontend\\pcrs-frontend\\src\\pages\\CaseDetails.tsx';

try {
  const content = fs.readFileSync(path, 'utf8');
  console.log("File length:", content.length);
  
  const target = "Parties fetching skipped";
  const idx = content.indexOf(target);
  console.log("Target found at:", idx);
  
  if (idx !== -1) {
      console.log("Snippet:", content.substring(idx - 50, idx + 100));
  } else {
      console.log("Not found.");
      // Print what is around line 100 just in case
      const lines = content.split('\n');
      // Adjust for 0-based index
      if (lines.length > 105) {
          for (let i = 98; i < 108; i++) {
              console.log(`Line ${i+1}: ${lines[i].trim()}`);
          }
      }
  }

} catch (e) { console.error(e); }
