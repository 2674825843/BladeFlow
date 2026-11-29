package io.bladeflow.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class EffectTest {
    @Test public void presetsRoundTrip()throws Exception{for(int i=0;i<6;i++){Effect e=Effect.preset(i),copy=Effect.fromJson(e.json());assertEquals(e.style,copy.style);assertEquals(e.color,copy.color);}}
    @Test public void untrustedAiParametersClamped()throws Exception{Effect e=Effect.fromJson("```json\n{\"style\":\"blade\",\"width\":999999,\"life\":-5,\"glow\":8,\"particles\":-6}\n```");assertEquals(40,e.width,.001);assertEquals(80,e.life);assertEquals(1,e.glow,.001);assertEquals(0,e.particles,.001);}
    @Test(expected=org.json.JSONException.class)public void arbitraryStylesRejected()throws Exception{Effect.fromJson("{\"style\":\"javascript\"}");}
    @Test(expected=org.json.JSONException.class)public void invalidColorsRejected()throws Exception{Effect.fromJson("{\"color\":\"url(https://example.com)\"}");}
}
