-- Fix column lengths for documents table
ALTER TABLE pcrsone.documents 
ALTER COLUMN digital_file_path TYPE VARCHAR(1000),
ALTER COLUMN document_upload TYPE VARCHAR(1000),
ALTER COLUMN view_the_uploaded_document TYPE VARCHAR(1000),
ALTER COLUMN file_name TYPE VARCHAR(500);

-- Verify the changes
SELECT 
    column_name,
    data_type,
    character_maximum_length
FROM information_schema.columns 
WHERE table_schema = 'pcrsone' 
  AND table_name = 'documents'
  AND column_name IN ('digital_file_path', 'document_upload', 'view_the_uploaded_document', 'file_name')
ORDER BY column_name;
