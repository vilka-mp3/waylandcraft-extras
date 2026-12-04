import struct, sys, os, shutil

ACC_PUBLIC = 0x0001
ACC_PRIVATE = 0x0002
ACC_PROTECTED = 0x0004


def parse_class(data):
    off = 8
    cp_count = struct.unpack_from('>H', data, off)[0]
    off += 2
    cp = [None] * cp_count
    i = 1
    while i < cp_count:
        tag = data[off]
        off += 1
        if tag == 1:
            length = struct.unpack_from('>H', data, off)[0]
            off += 2
            cp[i] = ('utf8', bytes(data[off:off+length]))
            off += length
        elif tag in (7, 8, 16, 19, 20):
            cp[i] = ('ref', struct.unpack_from('>H', data, off)[0])
            off += 2
        elif tag == 15:
            off += 3
        elif tag in (3, 4, 9, 10, 11, 12, 17, 18):
            off += 4
        elif tag in (5, 6):
            off += 8
            i += 1
        else:
            raise Exception('unknown constant pool tag %d' % tag)
        i += 1
    return off, cp


def widen_file(path, out_path):
    data = bytearray(open(path, 'rb').read())
    off, cp = parse_class(data)
    # class access flags
    acc = struct.unpack_from('>H', data, off)[0]
    acc = (acc | ACC_PUBLIC) & ~ACC_PRIVATE & ~ACC_PROTECTED
    struct.pack_into('>H', data, off, acc)
    off += 6
    ifc = struct.unpack_from('>H', data, off)[0]
    off += 2 + 2 * ifc
    for _kind in ('field', 'method'):
        cnt = struct.unpack_from('>H', data, off)[0]
        off += 2
        for _ in range(cnt):
            facc = struct.unpack_from('>H', data, off)[0]
            facc = (facc | ACC_PUBLIC) & ~ACC_PRIVATE & ~ACC_PROTECTED
            struct.pack_into('>H', data, off, facc)
            off += 6
            acnt = struct.unpack_from('>H', data, off)[0]
            off += 2
            for _ in range(acnt):
                alen = struct.unpack_from('>I', data, off + 2)[0]
                off += 6 + alen
    # class attributes - widen InnerClasses entries
    acnt = struct.unpack_from('>H', data, off)[0]
    off += 2
    for _ in range(acnt):
        name_idx = struct.unpack_from('>H', data, off)[0]
        alen = struct.unpack_from('>I', data, off + 2)[0]
        body_off = off + 6
        entry = cp[name_idx]
        name = entry[1] if entry and entry[0] == 'utf8' else b''
        if name == b'InnerClasses':
            count = struct.unpack_from('>H', data, body_off)[0]
            p = body_off + 2
            for _e in range(count):
                flags = struct.unpack_from('>H', data, p + 6)[0]
                flags = (flags | ACC_PUBLIC) & ~ACC_PRIVATE & ~ACC_PROTECTED
                struct.pack_into('>H', data, p + 6, flags)
                p += 8
        off = body_off + alen
    open(out_path, 'wb').write(bytes(data))


def main(src, dst):
    if os.path.exists(dst):
        shutil.rmtree(dst)
    for root, dirs, files in os.walk(src):
        for f in files:
            p = os.path.join(root, f)
            out = os.path.join(dst, os.path.relpath(p, src))
            os.makedirs(os.path.dirname(out), exist_ok=True)
            if f.endswith('.class'):
                widen_file(p, out)
            else:
                shutil.copy2(p, out)
    print('widened ->', dst)


main(sys.argv[1], sys.argv[2])
