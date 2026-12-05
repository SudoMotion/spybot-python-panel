import struct

path = '/Users/spider/.gemini/antigravity/brain/e89bdcb8-f092-4ca8-b44a-31c812ac4610/.user_uploaded/media_1795100521048_0f67f99f.mp4'
with open(path, 'rb') as f:
    data = f.read()

# Let's find moov atom
moov_offset = data.find(b'moov') - 4
moov_size = struct.unpack('>I', data[moov_offset:moov_offset+4])[0]
print(f'moov offset: {moov_offset}, size: {moov_size}')

# Check for stco / co64 inside moov
moov_data = data[moov_offset:moov_offset+moov_size]
stco_pos = 0
stco_list = []
while True:
    stco_pos = moov_data.find(b'stco', stco_pos)
    if stco_pos == -1:
        break
    stco_list.append(stco_pos)
    stco_pos += 4
print('stco occurrences inside moov:', stco_list)

co64_pos = 0
co64_list = []
while True:
    co64_pos = moov_data.find(b'co64', co64_pos)
    if co64_pos == -1:
        break
    co64_list.append(co64_pos)
    co64_pos += 4
print('co64 occurrences inside moov:', co64_list)
