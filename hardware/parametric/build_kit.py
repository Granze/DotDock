"""Bundle the same closed-rim Pixel 3a files offered by the site and repository."""
import argparse
import io
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
PIXEL = ROOT / 'hardware/pixel-3a'
MODEL = ROOT / 'hardware/parametric/DotDock.scad'
DEST = ROOT / 'site/assets'


def kit():
    files = {f.name: f.read_bytes() for f in [
        PIXEL / 'README.md', PIXEL / 'montaggio.html', PIXEL / 'CC-BY-4.0.txt',
        PIXEL / 'plates.py', ROOT / 'LICENSE', ROOT / 'brand/NOTICE.txt', MODEL,
    ]}
    for folder, extensions in [('3MF', ['3mf']), ('STL', ['stl']), ('Bambu', ['3mf']),
                               ('CAD', ['FCMacro', 'FCStd', 'step'])]:
        for extension in extensions:
            for path in (PIXEL / folder).glob('*.' + extension):
                files[path.relative_to(PIXEL).as_posix()] = path.read_bytes()
    for image in ['assembly.jpg', 'rear.jpg']:
        files['images/' + image] = (ROOT / 'docs/images' / image).read_bytes()
    files['README.md'] = (files['README.md'].replace(b'../../docs/images/', b'images/')
                          .replace(b'../../brand/NOTICE.txt', b'NOTICE.txt')
                          .replace(b'../../LICENSE', b'LICENSE'))
    payload = io.BytesIO()
    with zipfile.ZipFile(payload, 'w') as archive:
        for name, data in sorted(files.items()):
            entry = zipfile.ZipInfo('DotDock-Pixel-3a/' + name)
            entry.create_system = 3
            entry.external_attr = 0o100644 << 16
            archive.writestr(entry, data, compress_type=zipfile.ZIP_DEFLATED)
    return payload.getvalue()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--check', action='store_true', help='Compare the individual files without writing')
    check = parser.parse_args().check
    archive = DEST / 'DotDock-Pixel-3a-closed-beta.zip'
    scad = DEST / MODEL.name
    if check:
        with zipfile.ZipFile(archive) as current, zipfile.ZipFile(io.BytesIO(kit())) as expected:
            if (current.namelist() != expected.namelist()
                    or any(current.read(f) != expected.read(f) for f in expected.namelist())
                    or scad.read_bytes() != MODEL.read_bytes()):
                raise SystemExit('Rebuild the case kit with build_kit.py')
    else:
        archive.write_bytes(kit())
        scad.write_bytes(MODEL.read_bytes())
    print(archive)


if __name__ == '__main__':
    main()
