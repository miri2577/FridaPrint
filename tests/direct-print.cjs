// Run with Node and Playwright. The fake Android bridge never connects to a printer.
const {chromium}=require('playwright');
const assert=require('node:assert/strict');
const path=require('node:path');

(async()=>{
 const browser=await chromium.launch({executablePath:process.env.CHROME});
 try{
  for(const android of [true,false]){
   const page=await browser.newPage({viewport:{width:360,height:780}});
   page.setDefaultTimeout(5000);
   if(android)await page.addInitScript(()=>{
    window.jobs=[];
    window.FridaPrint={output:(mode,uri)=>window.jobs.push([mode,uri.startsWith('data:image/jpeg;base64,')]),colors(){},printers(){},updates(){}};
   });
   await page.route('https://fridaprint.invalid/**',r=>r.fulfill({path:path.resolve(__dirname,'../assets',path.basename(new URL(r.request().url()).pathname))}));
   await page.goto('https://fridaprint.invalid/index.html');
   await page.waitForFunction(()=>ready);
   if(android){
    await page.evaluate(()=>{document.querySelector('#print').click();document.querySelector('#print').click()});
    assert.deepEqual(await page.evaluate(()=>jobs),[['direct',true]]);
    assert.equal(await page.isVisible('#shade'),false);
    await page.click('#help');
    await page.click('#setup');
    assert(await page.isVisible('#paired')&&await page.isVisible('#colors'));
    await page.click('#compare');
    await page.click('#no');
    assert.equal(await page.evaluate(()=>jobs.length),1);
    await page.click('#help');
    await page.click('#savePicture');
    await page.click('#export');
    assert.deepEqual(await page.evaluate(()=>jobs[1]),['save',true]);
    await page.click('#dismiss');
    await page.waitForFunction(()=>!document.querySelector('#print').disabled);
    await page.evaluate(()=>{data=initial();document.querySelector('#print').click()});
    assert.equal(await page.evaluate(()=>jobs.length),2);
   }else{
    await page.click('#print');assert(await page.isVisible('#export'));
   }
   await page.close();
  }
  console.log('OK: direct JPEG, double tap, settings, comparison cancellation, save, blank page, browser export');
 }finally{await browser.close()}
})().catch(err=>{console.error(err);process.exitCode=1});
