package io.bladeflow.app;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;
import java.io.IOException;
public class EffectCollectionTest {
 private Effect e(String id,String name){Effect e=new Effect();e.id=id;e.name=name;return e;}
 @Test public void addingPackPreservesExistingCollection()throws Exception{Map<String,Effect> map=EffectCollection.merge(Arrays.asList(e("a","旧刀光")),Arrays.asList(e("b","新刀光")),Collections.emptyMap());assertEquals(2,map.size());assertEquals("旧刀光",map.get("a").name);}
 @Test public void matchingIdUpdatesOnlyThatEffect()throws Exception{Map<String,Effect> map=EffectCollection.merge(Arrays.asList(e("a","旧刀光"),e("b","保留")),Arrays.asList(e("a","新版")),Collections.emptyMap());assertEquals(2,map.size());assertEquals("新版",map.get("a").name);assertEquals("保留",map.get("b").name);}
 @Test public void assetReferencesRewrittenWithoutMutatingPackage()throws Exception{Effect e=e("a","图片");e.texture="textures/source.png";Map<String,String> paths=new HashMap<>();paths.put(e.texture,"textures/content-hash.png");Effect copy=EffectCollection.merge(Collections.emptyList(),Arrays.asList(e),paths).get("a");assertEquals("textures/content-hash.png",copy.texture);assertEquals("textures/source.png",e.texture);}
 @Test public void exportedBuiltinBecomesDeletableImportedCopy()throws Exception{Effect copy=EffectCollection.merge(Collections.emptyList(),Arrays.asList(e("builtin.base.0","青锋")),Collections.emptyMap()).values().iterator().next();assertEquals("imported.builtin.base.0",copy.id);}
 @Test public void pickerGroupsExistingAndImportedFruitNinjaBySource()throws Exception{
  Effect classic=e("builtin.theme.01","Classic");classic.category="扩展·忍者主题·复刻";
  Effect oldImport=e("authorized.classicplus100.basic","Old import");oldImport.category="经典版+ 1.0.0";
  Effect formerBuiltin=e("imported.builtin.classic161.original_slash","Former built-in");
  Effect independentPack=e(oldImport.id,"Pack update");independentPack.category="水果忍者";
  Effect saved=e("user.saved","Saved copy");saved.category="水果忍者";
  Map<String,Effect> merged=EffectCollection.merge(Arrays.asList(oldImport,saved),Arrays.asList(independentPack,formerBuiltin),Collections.emptyMap());
  assertEquals(3,merged.size());assertEquals("Pack update",merged.get(oldImport.id).name);
  assertEquals("经典",EffectCollection.categoryOf(classic));
  assertEquals("水果忍者",EffectCollection.categoryOf(oldImport));
  assertTrue(merged.values().stream().allMatch(item->"水果忍者".equals(EffectCollection.categoryOf(item))));
 }
 @Test(expected=IOException.class)public void oversizedImportRejectedBeforeCommit()throws Exception{List<Effect> existing=new ArrayList<>();for(int i=0;i<256;i++)existing.add(e("e"+i,"旧刀光"));EffectCollection.merge(existing,Arrays.asList(e("extra","新增")),Collections.emptyMap());}
}
