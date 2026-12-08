const {Verifier}=require('@pact-foundation/pact');
const path=require('node:path');
const fs=require('node:fs');
const dir=path.join(__dirname,'pacts');
new Verifier({provider:'Catalog',providerBaseUrl:process.env.CATALOG_URL||'http://localhost:8082',pactUrls:fs.readdirSync(dir).filter(f=>f.endsWith('.json')).map(f=>path.join(dir,f)),stateHandlers:{'seeded catalogue with product 1':async()=>{const res=await fetch((process.env.CATALOG_URL||'http://localhost:8082')+'/api/v1/products/1');if(!res.ok)throw Error('Run catalogue migrations first');}}}).verifyProvider().catch(e=>{console.error(e);process.exitCode=1;});
