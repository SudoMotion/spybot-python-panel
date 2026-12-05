import struct
import sys

def make_faststart(in_path, out_path):
    with open(in_path, 'rb') as f:
        data = bytearray(f.read())
    
    # Locate atoms
    offset = 0
    ftyp = None
    mdat = None
    moov = None
    
    while offset < len(data) - 8:
        size, name = struct.unpack('>I4s', data[offset:offset+8])
        name = name.decode('ascii', errors='ignore')
        if name == 'ftyp':
            ftyp = (offset, size)
        elif name == 'mdat':
            mdat = (offset, size)
        elif name == 'moov':
            moov = (offset, size)
        offset += size
        
    print(f"Found ftyp={ftyp}, mdat={mdat}, moov={moov}")
    if not (ftyp and mdat and moov):
        print("Missing required atoms!")
        return False
    
    if moov[0] < mdat[0]:
        print("File is already faststart (moov before mdat)!")
        with open(out_path, 'wb') as f:
            f.write(data)
        return True
    
    moov_data = bytearray(data[moov[0]:moov[0]+moov[1]])
    moov_size = moov[1]
    
    # Update stco tables inside moov
    stco_offset = 0
    while True:
        stco_offset = moov_data.find(b'stco', stco_offset)
        if stco_offset == -1:
            break
        # stco layout: 4 bytes size, 4 bytes 'stco', 1 byte version, 3 bytes flags, 4 bytes entry count
        count = struct.unpack('>I', moov_data[stco_offset+8:stco_offset+12])[0]
        print(f"Patching stco table at {stco_offset} with {count} entries")
        entry_offset = stco_offset + 12
        for _ in range(count):
            old_val = struct.unpack('>I', moov_data[entry_offset:entry_offset+4])[0]
            new_val = old_val + moov_size
            moov_data[entry_offset:entry_offset+4] = struct.pack('>I', new_val)
            entry_offset += 4
        stco_offset += 4
    
    # Build new file: ftyp + moov + mdat
    new_data = bytearray()
    new_data.extend(data[ftyp[0]:ftyp[0]+ftyp[1]])
    new_data.extend(moov_data)
    new_data.extend(data[mdat[0]:mdat[0]+mdat[1]])
    
    with open(out_path, 'wb') as f:
        f.write(new_data)
    print(f"Faststart MP4 written to {out_path} ({len(new_data)} bytes)")
    return True

make_faststart(
    '/Users/spider/.gemini/antigravity/brain/e89bdcb8-f092-4ca8-b44a-31c812ac4610/.user_uploaded/media_1795100521048_0f67f99f.mp4',
    '/Users/spider/SPYBOT/scratch/mario_preview_faststart.mp4'
)
