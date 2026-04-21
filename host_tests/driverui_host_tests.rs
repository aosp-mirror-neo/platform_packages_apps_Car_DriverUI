#[cfg(test)]
mod tests {
    use dc_figma_import::tools::libdcf_info::parse_dcf_info;
    use dc_figma_import::tools::libdcf_info::DcfError;
    use std::collections::HashMap;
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
        let mut harry_files_by_doc_id = HashMap::new();
        if let Ok(entries) = fs::read_dir(&harry_figma_dir) {
            for entry in entries.flatten() {
                let path = entry.path();
                if path.is_file() {
                    println!("DEBUG:   {:?}", path.file_name().unwrap());
                    match parse_dcf_info(&path) {
                        Ok(info) => {
                            harry_files_by_doc_id
                                .insert(info.document_id.clone(), (path.clone(), info));
                        }
                        Err(e) => {
                            println!("WARNING: Could not parse Harry prebuilt file {:?} to get document_id: {:?}", path, e);
                        }
                    }
                }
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

                if let Some((harry_path, harry_info)) = harry_files_by_doc_id.get(document_id) {
                    println!("DEBUG: Found matching Harry Prebuilt file at: {:?}", harry_path);
                    let driver_result = parse_dcf_info(&path);

                    match driver_result {
                        Ok(driver_info) => {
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
                        Err(driver_err) => {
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
                            println!("DriverUI file {:?} is an old DCF version, detailed parsing skipped as expected", filename_str);
                        }
                    }
                } else {
                    println!("WARNING: File {:?} exists in DriverUI but no matching parsed document ID found in Harry Prebuilt", filename_str);
                }
            }
        }

        // Note: The "Check for files only in Harry Prebuilt" check was mostly assuming
        // Harry files were named by document_id. Since they are logical names now, we could
        // reverse check against our map.
        for (doc_id, (harry_path, _)) in harry_files_by_doc_id.iter() {
            let expected_driver_ui_name = format!("ClusterDoc_{}.dcf", doc_id);
            let driver_ui_path = driver_ui_figma_dir.join(&expected_driver_ui_name);
            if !driver_ui_path.exists() {
                println!("WARNING: Document ID {:?} parsed from Harry Prebuilt file {:?} has no matching file in DriverUI ({:?})", doc_id, harry_path, driver_ui_path);
            }
        }
    }
}
