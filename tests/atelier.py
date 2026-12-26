"""Run from any folder with Playwright, Pillow and Chromium installed."""
from playwright.sync_api import sync_playwright
from PIL import Image
from pathlib import Path
import tempfile, http.server, threading, functools, io, shutil, os

class Static(http.server.SimpleHTTPRequestHandler):
    def log_message(self, *args): pass

base = Path(__file__).resolve().parents[1]
srv = http.server.ThreadingHTTPServer(('127.0.0.1',0),functools.partial(Static,directory=str(base/'assets')))
threading.Thread(target=srv.serve_forever,daemon=True).start()
with sync_playwright() as pw, tempfile.TemporaryDirectory() as output:
    out=Path(output)
    b=pw.chromium.launch(executable_path=shutil.which('chromium'),args=['--disable-dev-shm-usage'])
    p=b.new_page(viewport={'width':390,'height':805},has_touch=True,is_mobile=True)
    errors=[]
    p.on('pageerror',lambda e: errors.append(str(e)))
    p.set_default_timeout(6000)
    p.goto('http://127.0.0.1:%d/'%srv.server_port)
    p.wait_for_function('ready')
    print('Loaded',p.title())
    assert p.evaluate("worlds.length===10 && worlds.every(t=>t.entries.length===5)")
    assert p.evaluate("new Set(worlds.flatMap(t=>t.entries.map(e=>thumb(e)))).size") == 50
    for w,h in [(320,600),(360,710),(375,690),(384,708),(393,850),(412,911),(685,376),(768,1024),(390,805)]:
        p.set_viewport_size(dict(width=w,height=h))
        p.evaluate('fit()')
        bad=p.evaluate("""[...document.querySelectorAll('header button,#dock button')].filter(e=>e.getBoundingClientRect().right>innerWidth+2||e.getBoundingClientRect().bottom>innerHeight+2 || e.scrollWidth>e.offsetWidth+2).map(e=>e.id)""")
        if bad:print('check layout',w,h,bad)
    click=lambda id:p.locator('#'+id).click()
    click('layers');click('lib')
    for idx in range(10):
        p.locator('#worlds button').nth(idx).click()
        assert p.locator('#samples button').count()==5
        click('themes')
    p.locator('#worlds button').nth(4).click()
    p.locator('#samples button').first.click()
    p.wait_for_function("data.items[0].kind==='Einhorn'")
    print('50 distinct template previews and 10 categories')
    click('layers');click('fresh');click('yes')
    box=p.locator('#drawing').bounding_box()
    def stroke(y,start=.15):
        p.mouse.move(box['x']+box['width']*start,box['y']+box['height']*y)
        p.mouse.down()
        p.mouse.move(box['x']+box['width']*.85,box['y']+box['height']*y,steps=15)
        p.mouse.up()
    stroke(.5)
    alpha='pen.getImageData(320,430,1,1).data[3]'
    assert p.evaluate(alpha)==255
    click('rub');stroke(.5);assert p.evaluate(alpha)==0
    click('undo');assert p.evaluate(alpha)==255
    click('redo');assert p.evaluate(alpha)==0
    click('undo');click('sticker');p.locator('[aria-label="Stern"]').click()
    stroke(.5,.5);click('ok')
    click('text');click('write');p.fill('#words','Frida');click('writeOK');click('ok')
    click('layers');click('border')
    click('save');p.fill('#name','Sternchen');click('saveOK')
    p.wait_for_function('templates.length===1')
    assert p.evaluate("!('photo' in templates[0])")
    print('Brush, eraser, undo/redo, sticker, text, frame and template saving OK')
    for color in ('red','blue'):
        buf=io.BytesIO()
        Image.new('RGB',(400,620),color).save(buf,'JPEG')
        p.set_input_files('#gallery',dict(name='test.jpg',mimeType='image/jpeg',buffer=buf.getvalue()))
        p.wait_for_function('data.photo.startsWith("data:image/") && ctx.getImageData(90,350,1,1).data['+('0' if color=='red' else '2')+']>200')
        if color=='red':
            click('draw');click('clear');click('yes')
        click('layers');click('lib');p.locator('#mine button').first.click();click('use')
        p.wait_for_function("data.items.length===3&&tab==='photo'")
        click('print')
        with p.expect_download() as save:click('export')
        saved=Image.open(save.value.path())
        assert saved.size==(640,860) and saved.format=='JPEG' and saved.getpixel((90,350))[0 if color=='red' else 2]>220
        click('dismiss')
    click('layers');click('save')
    with p.expect_download() as png:click('png')
    result=Image.open(png.value.path())
    assert result.size==(640,860) and result.format=='PNG' and result.getpixel((90,350))[-1]==0 and result.getpixel((320,430))[-1]>0
    click('dismiss')
    p.wait_for_timeout(450)
    p.reload();p.wait_for_function("ready&&data.items.length===3&&templates.length===1")
    click('layers');click('lib')
    p.set_input_files('#overlay',dict(name='rahmen.png',mimeType='image/png',buffer=Path(png.value.path()).read_bytes()))
    p.wait_for_function("data.items[0].kind==='png'")
    print('Two photos, saved template, transparent PNG, JPEG, reopening, PNG import OK')
    assert not errors,errors
    b.close()
srv.shutdown()
