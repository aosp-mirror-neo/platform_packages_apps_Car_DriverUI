#[cfg(test)]
mod tests {
    use dc_figma_import::tools::libdcf_info::parse_dcf_info;
    use dc_figma_import::tools::libdcf_info::DcfError;
    use std::env;
    use std::fs;
    use std::path::{Path, PathBuf};

    fn find_directory(dir: &Path, dirname: &str) -> Option<PathBuf> {
        if dir.is_dir() {
            if let Ok(entries) = fs::read_dir(dir) {
                for entry in entries.flatten() {
                    let path = entry.path();
                    if path.is_dir() {
                        if path.ends_with(dirname) {
                            return Some(path);
                        }
                        if let Some(found) = find_directory(&path, dirname) {
                            return Some(found);
                        }
                    }
                }
            }
        }
        None
    }

    #[test]
    fn test_verify_dcf_files_match() {
        let current_dir = env::current_dir().unwrap();
        println!("Current working directory: {:?}", current_dir);

        let driver_ui_figma_dir = find_directory(&current_dir, "src/main/assets/figma")
            .or_else(|| find_directory(&current_dir, "figma")) // Fallback if structure is different
            .expect("Could not find DriverUI figma directory");

        println!("DriverUI Figma Dir: {:?}", driver_ui_figma_dir);

        let harry_figma_dir = find_directory(&current_dir, "data/assets/common/figma")
            .expect("Could not find Harry Prebuilt figma directory");

        println!("Harry Figma Dir: {:?}", harry_figma_dir);

        // DEBUG: List contents of harry_figma_dir
        println!("DEBUG: Contents of Harry Figma Dir:");
        if let Ok(entries) = fs::read_dir(&harry_figma_dir) {
            for entry in entries.flatten() {
                println!("DEBUG:   {:?}", entry.path().file_name().unwrap());
            }
        }

        let entries =
            fs::read_dir(&driver_ui_figma_dir).expect("Failed to read DriverUI figma dir");

        for entry in entries.flatten() {
            let path = entry.path();
            if path.is_file() {
                let filename_str = path.file_name().unwrap().to_str().unwrap();

                // Extract document_id from the new filename pattern
                let document_id =
                    filename_str.trim_start_matches("ClusterDoc_").trim_end_matches(".dcf");

                println!("Checking file: {:?}, Document ID: {}", filename_str, document_id);

                // Construct the expected filename in harry-prebuilt based on document_id
                let harry_original_filename = document_id.to_string();
                let harry_path = harry_figma_dir.join(harry_original_filename);

                println!("DEBUG: Looking for Harry Prebuilt file at: {:?}", harry_path);

                if !harry_path.exists() {
                    println!("WARNING: File {:?} exists in DriverUI but no matching original file found in Harry Prebuilt ({:?})", filename_str, harry_path);
                    continue;
                }

                let driver_result = parse_dcf_info(&path);
                let harry_result = parse_dcf_info(&harry_path);

                match (driver_result, harry_result) {
                    (Ok(driver_info), Ok(harry_info)) => {
                        // Both parsed successfully. Now compare.
                        if driver_info.dc_version >= 27 && harry_info.dc_version >= 27 {
                            if driver_info.dc_version != harry_info.dc_version {
                                panic!(
                                    "DC Version mismatch for {:?}: DriverUI={}, Harry={}",
                                    path, driver_info.dc_version, harry_info.dc_version
                                );
                            }
                            if driver_info.document_id != harry_info.document_id {
                                panic!(
                                    "Document ID mismatch for {:?}: DriverUI={}, Harry={}",
                                    path, driver_info.document_id, harry_info.document_id
                                );
                            }
                            if driver_info.figma_version != harry_info.figma_version {
                                panic!(
                                    "Figma Version mismatch for {:?}: DriverUI={}, Harry={}",
                                    path, driver_info.figma_version, harry_info.figma_version
                                );
                            }
                            if driver_info.name != harry_info.name {
                                panic!(
                                    "Name mismatch for {:?}: DriverUI={}, Harry={}",
                                    path, driver_info.name, harry_info.name
                                );
                            }
                            if driver_info.last_modified != harry_info.last_modified {
                                panic!(
                                    "Last Modified mismatch for {:?}: DriverUI={}, Harry={}",
                                    path, driver_info.last_modified, harry_info.last_modified
                                );
                            }
                            if driver_info.dcd_length != harry_info.dcd_length {
                                panic!(
                                    "DCD Length mismatch for {:?}: DriverUI={}, Harry={}",
                                    path, driver_info.dcd_length, harry_info.dcd_length
                                );
                            }
                            println!("Detailed match confirmed for {:?}", filename_str);
                        } else {
                            println!("Skipping detailed comparison for {:?} due to old DCF version (DriverUI: {}, Harry: {})",
                                filename_str, driver_info.dc_version, harry_info.dc_version);
                            // Still assert that basic document_id and name match, as these should always be present
                            if driver_info.document_id != harry_info.document_id {
                                panic!("Document ID mismatch (basic check) for {:?}: DriverUI={}, Harry={}", path, driver_info.document_id, harry_info.document_id);
                            }
                            if driver_info.name != harry_info.name {
                                panic!(
                                    "Name mismatch (basic check) for {:?}: DriverUI={}, Harry={}",
                                    path, driver_info.name, harry_info.name
                                );
                            }
                            println!("Basic info match confirmed for {:?}", filename_str);
                        }
                    }
                    (Err(driver_err), Err(harry_err)) => {
                        // Both failed to parse detailed info, which is expected for old versions.
                        if let DcfError::Parse(ref driver_err_msg) = driver_err {
                            if !driver_err_msg.contains("not supported for detailed info") {
                                panic!(
                                    "Unexpected error for DriverUI file {:?}: {:?}",
                                    path, driver_err_msg
                                );
                            }
                        } else {
                            panic!(
                                "Unexpected error type for DriverUI file {:?}: {:?}",
                                path, driver_err
                            );
                        }
                        if let DcfError::Parse(ref harry_err_msg) = harry_err {
                            if !harry_err_msg.contains("not supported for detailed info") {
                                panic!(
                                    "Unexpected error for Harry Prebuilt file {:?}: {:?}",
                                    harry_path, harry_err_msg
                                );
                            }
                        } else {
                            panic!(
                                "Unexpected error type for Harry Prebuilt file {:?}: {:?}",
                                harry_path, harry_err
                            );
                        }
                        println!("Both files are old DCF versions, detailed parsing skipped as expected for {:?}", filename_str);
                    }
                    (driver_result, harry_result) => {
                        // Mismatched parsing results (one Ok, one Err)
                        panic!("Mismatched parsing results for {:?}: DriverUI: {:?}, Harry Prebuilt: {:?}", path, driver_result, harry_result);
                    }
                }
            }
        }

        // Check for files only in Harry Prebuilt
        if let Ok(harry_entries) = fs::read_dir(&harry_figma_dir) {
            for entry in harry_entries.flatten() {
                let path = entry.path();
                if path.is_file() {
                    let doc_id = path.file_name().unwrap().to_str().unwrap();
                    let expected_driver_ui_name = format!("ClusterDoc_{}.dcf", doc_id);
                    let driver_ui_path = driver_ui_figma_dir.join(&expected_driver_ui_name);
                    if !driver_ui_path.exists() {
                        println!("WARNING: File {:?} exists in Harry Prebuilt but no matching file found in DriverUI ({:?})", doc_id, driver_ui_path);
                    }
                }
            }
        }
    }
}
