package io.bladeflow.app;
import org.junit.Test;
import static org.junit.Assert.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
public class EffectPackTest {
 private EffectPack read(String s)throws Exception{return EffectPack.read(new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8)));}
 private byte[] zip(String name,byte[] bytes)throws Exception{ByteArrayOutputStream b=new ByteArrayOutputStream();try(ZipOutputStream z=new ZipOutputStream(b)){z.putNextEntry(new ZipEntry(name));z.write(bytes);z.closeEntry();}return b.toByteArray();}
 @Test public void oldSingleEffectStillImports()throws Exception{EffectPack p=read("{\"name\":\"旧刀光\",\"style\":\"blade\"}");assertEquals(1,p.effects.size());assertEquals("旧刀光",p.effects.get(0).name);}
 @Test public void idStableWhenMissing()throws Exception{String s="{\"name\":\"星空\",\"style\":\"star\"}";assertEquals(read(s).effects.get(0).id,read(s).effects.get(0).id);}
 @Test public void packageWithLayersAndCustomPolygonRoundTrips()throws Exception{EffectPack p=read("{\"version\":1,\"effects\":[{\"id\":\"custom.crystal\",\"name\":\"晶体\",\"shape\":\"polygon\",\"polygon\":[0,-1,1,0,0,1,-1,0],\"layers\":[{\"color\":\"secondary\",\"width\":0.5,\"offset\":4}]}]}");EffectPack copy=EffectPack.read(new ByteArrayInputStream(p.write()));assertEquals(8,copy.effects.get(0).polygon.length);assertEquals(1,copy.effects.get(0).layers.size());assertEquals(4,copy.effects.get(0).layers.get(0).offset,.01);}
 @Test(expected=IOException.class)public void missingAssetsRejectedBeforeInstallation()throws Exception{read("{\"texture\":\"textures/missing.png\"}");}
 @Test(expected=IOException.class)public void zipTraversalRejected()throws Exception{EffectPack.read(new ByteArrayInputStream(zip("../manifest.json","{}".getBytes(StandardCharsets.UTF_8))));}
 @Test(expected=IOException.class)public void duplicateEffectIdsRejected()throws Exception{read("{\"effects\":[{\"id\":\"same\"},{\"id\":\"same\"}]}");}
 @Test(expected=IOException.class)public void futureFormatRejectedClearly()throws Exception{read("{\"version\":9,\"effects\":[{}]}");}
 @Test(expected=IOException.class)public void decompressionLimitEnforced()throws Exception{byte[] bytes=new byte[EffectPack.MAX_JSON+1];EffectPack.read(new ByteArrayInputStream(zip("manifest.json",bytes)));}
 @Test(expected=org.json.JSONException.class)public void remoteTextureUrlRejected()throws Exception{read("{\"texture\":\"https://example.com/image.png\"}");}
 @Test public void pngAssetSurvivesExportImport()throws Exception{EffectPack p=new EffectPack();Effect e=new Effect();e.id="test.image";e.texture="textures/one.png";p.effects.add(e);byte[] png=Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jU1sAAAAASUVORK5CYII=");p.assets.put(e.texture,png);EffectPack copy=EffectPack.read(new ByteArrayInputStream(p.write()));assertArrayEquals(png,copy.assets.get(e.texture));assertEquals("textures/one.png",copy.effects.get(0).texture);}
 @Test public void completeBuiltinCollectionValid()throws Exception{try(InputStream in=new FileInputStream("src/main/assets/builtin.json")){EffectPack p=EffectPack.read(in);assertEquals(60,p.effects.size());Set<String> ids=new HashSet<>();for(Effect e:p.effects){assertTrue(ids.add(e.id));Effect.fromJson(e.json());}}}
 @Test public void deliveredExternalPackValid()throws Exception{try(InputStream in=new FileInputStream("../examples/sample.bladepack")){EffectPack p=EffectPack.read(in);assertEquals(3,p.effects.size());assertEquals(1,p.assets.size());assertEquals(3,EffectPack.read(new ByteArrayInputStream(p.write())).effects.size());}}
}
