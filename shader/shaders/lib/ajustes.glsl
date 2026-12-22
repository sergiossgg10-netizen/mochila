// ---------- Ajustes (se cambian desde el menú de shaders)
#define SOMBRAS                     // Sombras del sol y la luna
#define SOMBRAS_SUAVES 1            // [0 1 2]
#define VEGETACION_ONDEA            // Hojas, hierba y flores se mecen
#define VIENTO 1.0                  // [0.4 0.6 0.8 1.0 1.3 1.6 2.0]
#define AGUA_OLAS                   // Ondas en el agua
#define AGUA_REFLEJOS               // El agua refleja el cielo
#define NIEBLA 1.0                  // [0.0 0.5 1.0 1.5 2.0]
#define CALIDEZ 1.0                 // [0.0 0.5 1.0 1.5 2.0]
#define SATURACION 1.04             // [0.9 1.0 1.04 1.12 1.2 1.3]
#define EXPOSICION 1.0              // [0.7 0.85 1.0 1.15 1.3]
#define VINETA 1.0                  // [0.0 0.5 1.0 1.5]
const int shadowMapResolution = 1536;   // [1024 1536 2048 3072]
const float shadowDistance = 96.0;      // [64.0 80.0 96.0 128.0 160.0]
const float sunPathRotation = -25.0;    // [-40.0 -30.0 -25.0 -15.0 0.0 15.0 25.0]
