const {PactV3, MatchersV3}=require('@pact-foundation/pact');
const assert=require('node:assert/strict');
const path=require('node:path');
const provider=new PactV3({consumer:'PartnerStore',provider:'Catalog',dir:path.join(__dirname,'pacts')});
provider.given('seeded catalogue with product 1').uponReceiving('fetch an existing product')
  .withRequest({method:'GET',path:'/api/v1/products/1'})
  .willRespondWith({status:200,headers:{'Content-Type':'application/json'},body:{id:MatchersV3.integer(1),name:MatchersV3.string('Hijab chiffon nude'),category:MatchersV3.string('HIJAB'),price:MatchersV3.number(25.0),currency:'TND',partnerSlug:MatchersV3.string('lune-modeste')}});
provider.executeTest(async ({url})=>{
 const res=await fetch(url+'/api/v1/products/1');assert.equal(res.status,200);const p=await res.json();assert.equal(p.id,1);assert.equal(p.currency,'TND');assert.equal(typeof p.price,'number');
}).catch(e=>{console.error(e);process.exitCode=1;});
