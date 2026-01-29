-- Check current column lengths for documents table
SELECT 
    column_name,
    data_type,
    character_maximum_length
FROM information_schema.columns 
WHERE table_schema = 'pcrsone' 
  AND table_name = 'documents'
  AND column_name IN ('digital_file_path', 'document_upload', 'view_the_uploaded_document', 'file_name')
ORDER BY column_name;
