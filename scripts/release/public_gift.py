"""Package the owner-approved release gift, with no handwritten signature bytes."""
import hashlib, io, struct, zipfile

GIFT_VERSION = 46
GIFT_ARCHIVE = 'christmas-2026-gift.zip'

def add_public_gift(src, payload_path, dest):
    base=src.read_bytes()
    payload=payload_path.read_bytes()
    assert hashlib.sha256(payload).hexdigest()=='7f498fbb3e4d2e0df43bf5a02323111439af9b7682eff39bf254b6be1f56a1fe'
    with zipfile.ZipFile(io.BytesIO(payload)) as z:
        assert len(z.namelist())==9 and z.testzip() is None
        with zipfile.ZipFile(io.BytesIO(z.read('dedication.pack'))) as note:
            assert set(note.namelist())=={'note.json','hall.jpg','control.png'} and note.testzip() is None
    magic=b'APK Sig Block 42'
    u64=lambda a:struct.unpack_from('<Q',base,a)[0]
    u32=lambda a:struct.unpack_from('<I',base,a)[0]
    tail=next(x for x in range(len(base)-22,max(-1,len(base)-65558),-1) if base[x:x+4]==b'PK\x05\x06' and struct.unpack_from('<H',base,x+20)[0]==len(base)-x-22)
    cd=u32(tail+16)
    assert u32(tail+4)==0 and cd+u32(tail+12)==tail and base[cd-16:cd]==magic
    n=u64(cd-24); start=cd-n-8
    assert 0<=start and 24<=n<=9*1024*1024 and u64(start)==n
    pos=start+8; end=cd-24; pairs=[]
    while pos<end:
        k=u64(pos)
        assert k>=4 and pos+8+k<=end and u32(pos+8)!=0x52434746
        pairs.append(base[pos:pos+8+k])
        pos+=8+k
    assert pos==end
    pairs.append(struct.pack('<QI',len(payload)+4,0x52434746)+payload)
    body=b''.join(pairs)
    n=len(body)+24
    new_cd=start+n+8
    assert n<=9*1024*1024 and new_cd<2**32
    with dest.open('xb') as f:
        f.write(base[:start]+struct.pack('<Q',n)+body+struct.pack('<Q',n)+magic+base[cd:tail+16]+struct.pack('<I',new_cd)+base[tail+20:])
    with zipfile.ZipFile(src) as a, zipfile.ZipFile(dest) as b:
        assert [(x.filename,x.CRC,x.header_offset) for x in a.infolist()]==[(x.filename,x.CRC,x.header_offset) for x in b.infolist()]
        assert b.testzip() is None
