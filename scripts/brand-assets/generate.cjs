// The SVG is the sole editable source. Generated files are committed for builds
// that do not have Node or sharp, including the Android and Xcode toolchains.
const fs = require('node:fs');
const path = require('node:path');
const sharp = require('sharp');
const root = path.resolve(__dirname, '../..');
const original = fs.readFileSync(path.join(root, 'design/brand/atlas-icon.svg'), 'utf8');
const transparent = original.replace(/\s*<rect id="background"[^>]*\/>/, '');
if (transparent === original) throw new Error('Canonical background element missing');
const mkdir = p => fs.mkdirSync(path.dirname(p), { recursive: true });
const write = (name, bytes) => { const p = path.join(root, name); mkdir(p); fs.writeFileSync(p, bytes); };
const render = (svg, size) => sharp(Buffer.from(svg)).resize(size, size).png().toBuffer();

async function main() {
  write('windows_parent/frontend/public/atlas-mark.svg', original);
  const master = await render(original, 1024);
  write('windows_parent/assets/atlas-icon.png', await sharp(master).resize(256, 256).png().toBuffer());
  const sizes = [16, 24, 32, 48, 64, 128, 256];
  const images = await Promise.all(sizes.map(size => sharp(master).resize(size, size).png().toBuffer()));
  const header = Buffer.alloc(6 + 16 * sizes.length);
  header.writeUInt16LE(1, 2); header.writeUInt16LE(sizes.length, 4);
  let offset = header.length;
  sizes.forEach((size, i) => {
    const pos = 6 + i * 16;
    header[pos] = size === 256 ? 0 : size; header[pos + 1] = header[pos];
    header.writeUInt16LE(1, pos + 4); header.writeUInt16LE(32, pos + 6);
    header.writeUInt32LE(images[i].length, pos + 8); header.writeUInt32LE(offset, pos + 12);
    offset += images[i].length;
  });
  write('windows_parent/assets/atlas-icon.ico', Buffer.concat([header, ...images]));
  // iOS requires an opaque image; the OS applies the rounded mask.
  write('ios_parent/AtlasKidParent/Assets.xcassets/AppIcon.appiconset/AppIcon.png',
    await sharp(master).flatten({background:'#17265d'}).png().toBuffer());
  const foreground = await render(transparent, 336);
  const adaptive = await sharp({create:{width:432,height:432,channels:4,background:'#00000000'}})
    .composite([{input:foreground,left:48,top:48}]).png().toBuffer();
  for (const app of ['android_app', 'android_parent']) {
    const res = `${app}/app/src/main/res`;
    write(`${res}/drawable-nodpi/atlas_launcher_foreground.png`, adaptive);
    if (app === 'android_app') write(`${res}/drawable-nodpi/atlas_brand_icon.png`, await sharp(master).resize(256, 256).png().toBuffer());
    for (const [density,size] of Object.entries({mdpi:48,hdpi:72,xhdpi:96,xxhdpi:144,xxxhdpi:192})) {
      write(`${res}/mipmap-${density}/atlas_launcher.png`, await sharp(master).resize(size,size).png().toBuffer());
    }
  }
}
main().catch(error => { console.error(error); process.exitCode = 1; });
