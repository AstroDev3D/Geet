uniform shader content;
uniform float2 size;
uniform float wobble;

half4 main(float2 fragCoord) {
    float2 safeSize = max(size, float2(1.0, 1.0));
    float2 uv = fragCoord / safeSize;
    float2 center = float2(0.5, 0.5);
    float2 diff = uv - center;
    
    // Convert to aspect-corrected distance so the pill shape lenses correctly at edges
    float aspect = safeSize.x / safeSize.y;
    float2 diffAspect = diff * float2(aspect, 1.0);
    float dist = length(diffAspect);
    
    // Smooth lensing at the edges
    float k = -0.08; 
    float ripple = wobble * 0.05 * sin(dist * 15.0 - wobble * 2.0);
    
    // Lens distortion based on distance
    float2 sampleUV = uv + diff * (k + ripple) * (dist * dist);
    
    // Clamp to avoid sampling outside
    sampleUV = clamp(sampleUV, float2(0.0, 0.0), float2(1.0, 1.0));
    
    return content.eval(sampleUV * safeSize);
}
