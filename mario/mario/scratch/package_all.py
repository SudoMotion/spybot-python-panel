import os
import zipfile
import hashlib
import shutil

def make_flashable_zip(source_dir, output_zip_path):
    print(f"Building flashable zip: {output_zip_path} from {source_dir}...")
    with zipfile.ZipFile(output_zip_path, 'w', compression=zipfile.ZIP_DEFLATED) as zf:
        for root, dirs, files in os.walk(source_dir):
            for file in sorted(files):
                if file.startswith('.') or file.endswith('.pyc') or file == 'stream.mp4':
                    continue
                file_path = os.path.join(root, file)
                rel_path = os.path.relpath(file_path, source_dir)
                zf.write(file_path, rel_path)
    
    size = os.path.getsize(output_zip_path)
    sha256 = hashlib.sha256(open(output_zip_path, 'rb').read()).hexdigest()
    print(f"Created {output_zip_path}: {size:,} bytes | SHA-256: {sha256}")
    return size, sha256

def make_project_zip(proj_root, output_zip_path):
    print(f"Building complete project zip: {output_zip_path}...")
    exclude_dirs = {'.git', 'venv', '.idea', '__pycache__', 'backups', 'node_modules', 'scratch', '.gradle', 'build'}
    if os.path.exists(output_zip_path):
        os.remove(output_zip_path)

    with zipfile.ZipFile(output_zip_path, 'w', compression=zipfile.ZIP_DEFLATED) as zf:
        for root, dirs, files in os.walk(proj_root):
            dirs[:] = [d for d in dirs if d not in exclude_dirs]
            for file in sorted(files):
                if file.endswith('.zip') or file.endswith('.mp4') or file.startswith('.') or file.endswith('.pyc') or file.endswith('.bak'):
                    continue
                file_path = os.path.join(root, file)
                rel_path = os.path.relpath(file_path, proj_root)
                zf.write(file_path, rel_path)

    size = os.path.getsize(output_zip_path)
    sha256 = hashlib.sha256(open(output_zip_path, 'rb').read()).hexdigest()
    print(f"Created {output_zip_path}: {size:,} bytes | SHA-256: {sha256}")
    return size, sha256

if __name__ == '__main__':
    base_dir = '/Users/spider/SPYBOT'
    mario_module_dir = os.path.join(base_dir, 'mario_module')
    
    # 1. Build flashable zip for Android Phone (Magisk / KernelSU)
    flashable_zip = os.path.join(base_dir, 'PHONE_MAGISK_MODULE_TO_FLASH.zip')
    make_flashable_zip(mario_module_dir, flashable_zip)

    # 2. Build complete project source code zip for PC Backup
    project_zip = os.path.join(base_dir, 'PC_FULL_PROJECT_BACKUP.zip')
    make_project_zip(base_dir, project_zip)
