"""Bundle all artwork, code and fonts into one offline HTML file."""
from pathlib import Path
import base64, sys
src=Path(__file__).resolve().parents[1]/'assets'
def inline(filename,mime):
    return 'data:'+mime+';base64,'+base64.b64encode((src/filename).read_bytes()).decode('ascii')
page=(src/'index.html').read_text()
css=(src/'style.css').read_text()
for font in src.glob('*.ttf'):
    css=css.replace('url('+font.name+')','url('+inline(font.name,'font/ttf')+')')
page=page.replace('<link rel="stylesheet" href="style.css">','<style>'+css+'</style>')
for name in ['art.js','themes.js','studio.js']:
    js=(src/name).read_text().replace('img.src=src','img.src=src==="bergsee.jpg"?"'+inline('bergsee.jpg','image/jpeg')+'":src')
    page=page.replace('<script src="'+name+'"></script>','<script>'+js+'</script>')
page=page.replace('</body>','<!-- '+''.join(f.read_text() for f in src.glob('*OFL.txt')).replace('--','–')+' -->\n</body>')
Path(sys.argv[1]).write_text(page)
