package io.github.hotline404x.openaurum

internal const val modelVertex="""#version 300 es
precision highp float;
layout(location=0) in vec3 pos;
layout(location=1) in vec3 normal;
layout(location=2) in vec2 uv;
layout(location=3) in vec2 kind;
uniform mat4 camera;
uniform mat4 orbit;
uniform vec4 state[112];
uniform float capFinish[112];
out vec3 norm;
out vec3 point;
out vec2 tex;
flat out vec4 led;
flat out float surface;
flat out float tint;
flat out float slot;
void main() {
    slot=kind.x;
    int i=int(slot);
    surface=kind.y;
    led=state[i];
    tint=capFinish[i];
    vec3 p=pos;
    if(surface==1. || surface==2. || surface==8.) p.y-=led.w*.166;
    norm=mat3(orbit)*normal;
    point=(orbit*vec4(p,1.)).xyz;
    gl_Position=camera*vec4(point,1.);
    tex=uv;
}
"""
internal const val modelFragment="""#version 300 es
precision highp float;
in vec3 norm;
in vec3 point;
in vec2 tex;
flat in vec4 led;
flat in float surface;
flat in float tint;
flat in float slot;
uniform sampler2D atlas;
uniform vec3 options;
out vec4 frag;
void main(){
    vec3 n=normalize(norm);
    vec3 l=normalize(vec3(-.38,.75,.52));
    vec3 v=normalize(vec3(0.,0.,options.z)-point);
    float diffuse=.59+.47*max(dot(n,l),0.);
    float spec=pow(max(dot(n,normalize(l+v)),0.),30.)*.22;
    float fresnel=pow(1.-max(dot(n,v),0.),4.);
    vec3 reflected=reflect(-v,n);
    float strip=pow(max(0.,dot(reflected,normalize(vec3(.8,.44,-.24)))),12.);
    vec3 base=vec3(.081,.094,.13);
    vec3 emission=vec3(0.);
    if(surface==1. || surface==2.){
        base=mix(vec3(.105,.197,.264),vec3(.21,.111,.235),tint);
        if(tint>1.5) base=vec3(.59,.064,.185);
        base+=led.rgb*.09+led.w*.22;
        if(surface==2.){
            vec2 uv=(vec2(mod(slot,8.),floor(slot/8.))+tex*.98+.01)/vec2(8.,16.);
            float ink=texture(atlas,uv).r;
            emission=ink*(.50+.80*led.rgb);
            base+=.035*(1.-length(tex-.5));
        } else emission=.15*led.rgb;
    } else if(surface==3.){
        float edge=max(abs(tex.x-.5),abs(tex.y-.5));
        float ao=mix(.98,.28+.72*smoothstep(.26,.51,edge),options.x);
        base=vec3(.10,.12,.16)*ao;
        emission=led.rgb*ao*1.25;
        spec=0.;
    } else if(surface==4.) base=vec3(.14,.16,.19);
    else if(surface==5.) base=vec3(.17,.16,.22)+led.rgb*.27;
    else if(surface==6.) base=vec3(.031);
    else if(surface==7.) base=vec3(.44,.46,.50);
    else if(surface==8.) base=vec3(.80,.18,.32);
    vec3 color=base*diffuse+options.y*(spec+strip*.14+fresnel*.09)+emission;
    frag=vec4(color,1.);
}
"""
