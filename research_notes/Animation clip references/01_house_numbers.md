# Animation house numbers

Each transform channel counts once per timestamp. A constant counts at 0 s. Peaks are absolute local rotation components in degrees. String components are counted and skipped. A dash means there was no measurable value. An asterisk marks a length taken from the last key.

Rig trees show every bone under its parent.

## Tyrannosaurus

```text
root
  thighLeft
    calfLeft
      ankleLeft
        footLeft
  thighRight
    calfRight
      ankleRight
        footRight
  hips
    shoulders
      shoulderUnder
      chest
        belly1
      neck1
        neck2
          neck3
            neck3_cube
            neck4
              bone
              head
                snout1
                  snout2
                    snout3
                  snout2B
                    snout3B
                head2
                  jawLower1
                    jawLower2
                      jawLower3
                        jawLower4
                          jawLower5
                            lowerJaw6B
                        teethLowerLeft3
                        teethLowerRight3
                        teethLowerFront
                      teethLowerLeft2
                      teethLowerRight2
                    cheekLeft
                    throat5
                    cheekRight
                    newcube3
                    newcube30
                    newcube4
                crest1L
                  crest2L
                  crest1BL
                  crest3L
                    crest4L
                      crest5L
                crest1R
                  crest2R
                  crest1BR
                  crest3R
                    crest4R
                      crest5R
                jawUpper1
                  jawUpper2
                    teethUpperLeft3
                    teethUpperRight3
                    teethUpperFront
                  teethUpperLeft2
                  teethUpperRight2
                newcube
                newcube6
                  newcube1
                  newcube2
                newcube0
                newcube5
        throat1
          throat2
            throat3
              throat4
      bicepLeft
        forearmLeft
          leftMiddleFinger
            clawMiddleFingerL
            leftIndexFinger
              clawIndexFingerL
      bicepRight
        forearmRight
          rightMiddleFinger
            clawMiddleFingerR
            rightIndexFinger
              clawIndexFingerR
    belly2
      tailLower
    tail1
      tail2
        tail3
          tail4
```

- body/hips — hips
- neck — neck1, neck2, neck3, neck4
- head — head, head2
- jaw — jawLower1, jawLower2, jawLower3, jawLower4, jawLower5, lowerJaw6B, jawUpper1, jawUpper2
- tail — tail1, tail2, tail3, tail4

| Clip | Length (s) | Loop | Keyed bones | Keys | Keys/s | First (s) | Last (s) | Body/hips (°) | Neck (°) | Head (°) | Jaw (°) | Tail (°) | Skipped strings |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `move.walk` | 2.25 | true | 90 | 2236 | 993.778 | 0.0 | 2.25 | 15.773 | 17.044 | 9.773 | 11.421 | 12.551 | 0 |
| `run` | 1 | true | 91 | 1331 | 1331.0 | 0.0 | 1.0 | 7.755 | 26.115 | 1.723 | 7.072 | 14.475 | 0 |
| `swim` | 6 | true | 35 | 43 | 7.167 | 0.0 | 0.0 | 0 | 0 | 0 | 0 | 0 | 59 |
| `drink` | 9.125 | false | 90 | 6800 | 745.205 | 0.0 | 9.12 | 31.749 | 24.994 | 17.366 | 27.808 | 35.203 | 0 |
| `attack1` | 1 | true | 16 | 74 | 74.0 | 0.0 | 1.0 | 0 | 1.78 | 0 | 0 | 6 | 86 |
| `speak` | 2.875 | true | 90 | 2546 | 885.565 | 0.0 | 2.88 | 3.636 | 13.767 | 30.091 | 42.254 | 6.903 | 0 |
| `sniffair` | 6 | true | 86 | 2018 | 336.333 | 0.0 | 6.0 | 11.445 | 17.962 | 6.921 | 0 | — | 0 |
| `sniffground` | 7.5833 | true | 90 | 4849 | 639.431 | 0.0 | 7.58 | 14.639 | 17.831 | 5.566 | 0 | 14.488 | 0 |
| `shakebody` | 2.5 | false | 10 | 98 | 39.2 | 0.0 | 2.5 | 1.66 | 10 | 10 | — | 1.08 | 0 |
| `shakehead` | 3.0833 | false | 90 | 1825 | 591.898 | 0.0 | 3.08 | 4.552 | 18.893 | 3.011 | 2.708 | 2.527 | 0 |
| `scratch` | 6.125 | true | 90 | 4877 | 796.245 | 0.0 | 6.12 | 12.527 | 26.423 | 26.9 | 7.67 | 11.561 | 0 |
| `eat1` | 4.21 | false | 90 | 3278 | 778.622 | 0.0 | 4.21 | 25.375 | 22.023 | 29.577 | 57.091 | 49.304 | 0 |
| `eat2` | 3.875 | false | 13 | 137 | 35.355 | 0.0 | 3.875 | 0 | 10 | 0 | 0 | 0 | 76 |
| `flinch` | 1.4167 | false | 23 | 331 | 233.642 | 0.0 | 1.4167 | 14.19 | 21.21942 | 39.45228 | — | 13.65 | 0 |
| `jump/fall` | 4 | true | 29 | 32 | 8.0 | 0.0 | 0.0 | 0 | 0 | 0 | — | 0 | 40 |
| `lookleft` | 2.5 | hold_on_last_frame | 6 | 24 | 9.6 | 0.0 | 2.5 | 5 | 15 | 12.5 | — | — | 0 |
| `lookright` | 2.5 | hold_on_last_frame | 9 | 36 | 14.4 | 0.0 | 2.5 | 5 | 15 | 30.5 | — | — | 0 |
| `turn_right` | — | hold_on_last_frame | 23 | 28 | — | 0.0 | 0.0 | 5 | 10 | 3.68972 | — | 10 | 0 |
| `turn_left` | — | hold_on_last_frame | 23 | 27 | — | 0.0 | 0.0 | 5 | 10 | 4.13145 | — | 10 | 0 |
| `nesting` | 2.5 | true | 17 | 73 | 29.2 | 0.0 | 2.5 | 2 | 0.60681 | 1.60186 | — | 0 | 18 |
| `dead` | 0.9583 | hold_on_last_frame | 32 | 478 | 498.8 | 0.0 | 0.9583 | 82.89963 | 26.56 | 21.75503 | — | 31.04 | 0 |
| `rest` | 3.46 | hold_on_last_frame | 90 | 3065 | 885.838 | 0.0 | 3.46 | 11.077 | 29.05 | 9.413 | 0 | 20.752 | 0 |
| `getup` | 3.04 | hold_on_last_frame | 90 | 3065 | 1008.224 | 0.0 | 3.04 | 11.077 | 29.05 | 9.413 | 0 | 20.752 | 0 |
| `roar` | 7.5417 | true | 90 | 6708 | 889.455 | 0.0 | 7.54 | 20.07 | 22.356 | 32.021 | 60.186 | 10.274 | 0 |
| `misc.idle` | — | true | 8 | 8 | — | 0.0 | 0.0 | 0 | 0 | 0 | — | 0 | 11 |
| `restidle` | — | hold_on_last_frame | 90 | 270 | — | 0.0 | 0.0 | 1.496 | 16.783 | 0 | 0 | 5.157 | 4 |

## Velociraptor

```text
bone
  hips
    shoulders
      bicepRight
        forearmRight
          rightMiddleFinger
            rightIndexFinger
              clawIndexFingerR
            rightRingFinger
              clawRingFingerR
            clawMiddleFingerR
          quills17
        quills16
      bicepLeft
        forearmLeft
          leftMiddleFinger
            leftRingFinger
              clawRingFingerL
            leftIndexFinger
              clawIndexFingerL
            clawMiddleFingerL
          quills15
        quills14
      neck1
        neck2
          neck3
            neck4
              neck5
                quills4
                quills5
                quills6
                head
                  quills1
                  quills2
                  quills3
                  headA
                    crest1LNublar
                      crest2LNublar
                    crest1RNublar
                      crest2RNublar
                    head2
                      jawLower1
                        jawLower2
                          jawLower4
                            teethLowerLeft2
                            teethLowerFront
                            teethLowerRight2
                            jawLower5
                              jawLower6
                                jawLower7
                                jawLower6b
                          teethLowerLeft1
                          teethLowerRight1
                        jawLower3
                        cheekLeft
                        cheekRight
                        throat7
                          throat8
                        jawLower1B
                        jawLower1C
                        jawLower1D
                    snout1
                      snout2
                        snout3
                          snout4
                    jawUpper1
                      jawUpper2
                        teethUpperLeft2
                        teethUpperFront
                        teethUpperRight2
                      teethUpperLeft1
                      teethUpperRight1
                    crest1LSorna
                      crest2LSorna
                      crest3LSorna
                        crest4LSorna
                    crest1RSorna
                      crest2RSorna
                      crest3RSorna
                        crest4RSorna
                    eye_Left
                    eye_Right
                    forehead
              quills7
              quills8
              quills9
            quills10
            quills11
            quills12
        throat1
          throat2
            throat3
              throat4
                throat5
      shoulderUnder
      chest
        belly1
    tail1
      tail2
        tail3
          tail4
    belly2
      tailLower
      pubis
  thighLeft
    calfLeft
      ankleLeft
        footLeft
          toeLeft
            toeClawLeft1
              toeClawLeft2
  legUpperRight
    calfRight
      ankleRight
        footRight
          toeRight
            toeClawRight1
              toeClawRight2
```

- body/hips — hips
- neck — neck1, neck2, neck3, neck4, neck5
- head — head, headA, head2
- jaw — jawLower1, jawLower2, jawLower4, jawLower5, jawLower6, jawLower7, jawLower6b, jawLower3, jawLower1B, jawLower1C, jawLower1D, jawUpper1, jawUpper2
- tail — tail1, tail2, tail3, tail4

| Clip | Length (s) | Loop | Keyed bones | Keys | Keys/s | First (s) | Last (s) | Body/hips (°) | Neck (°) | Head (°) | Jaw (°) | Tail (°) | Skipped strings |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `move.walk` | 0.9583 | true | 37 | 356 | 371.491 | 0.0 | 0.9583 | 9.92615 | 16.5 | 5 | — | 22.50226 | 0 |
| `run` | 0.7083 | true | 36 | 236 | 333.192 | 0.0 | 0.7083 | 22.37577 | 17.80202 | 20 | — | 12.5 | 0 |
| `swim` | 4 | true | 36 | 53 | 13.25 | 0.0 | 4.0 | — | — | — | 10 | — | 99 |
| `drink2` | 9.5417 | true | 28 | 1168 | 122.41 | 0.0 | 9.5417 | 35.23672 | 56.39 | 29.38038 | 19.16615 | 16.68 | 0 |
| `drink` | 3.625 | false | 38 | 271 | 74.759 | 0.0 | 3.625 | 32.5 | 49.64 | 32.49 | 34 | 25 | 18 |
| `rest` | 1.375 | hold_on_last_frame | 24 | 316 | 229.818 | 0.0 | 1.375 | 11.06 | 33.13 | 0 | — | 16.67 | 0 |
| `sleep` | 2.75 | hold_on_last_frame | 25 | 266 | 96.727 | 0.0 | 3.0 | 10 | 41.38 | 0 | — | 41.39 | 0 |
| `attack1` | 1.5 | true | 28 | 168 | 112.0 | 0.0 | 1.5 | 14 | 28 | 16 | 34 | 15 | 0 |
| `left_claw_down` | 0.5 | false | 1 | 2 | 4.0 | 0.0 | 0.1667 | — | — | — | — | — | 0 |
| `right_claw_down` | 0.5 | false | 1 | 2 | 4.0 | 0.0 | 0.1667 | — | — | — | — | — | 0 |
| `lookright` | 4.3333 | hold_on_last_frame | 6 | 12 | 2.769 | 0.0 | 0.375 | — | 25 | 7.5 | — | — | 0 |
| `lookleft` | 0.5417 | hold_on_last_frame | 6 | 12 | 22.152 | 0.0 | 0.375 | — | 25 | 7.5 | — | — | 0 |
| `jump/fall` | 2 | true | 18 | 22 | 11.0 | 0.0 | 0.0 | — | 15 | 10 | — | 0 | 19 |
| `dead` | 1.75 | hold_on_last_frame | 48 | 370 | 211.429 | 0.0 | 1.75 | 82.8 | 36 | 30.52709 | 22.59 | 18 | 0 |
| `scratch` | 1.75 | true | 41 | 317 | 181.143 | 0.0 | 1.75 | 21.63 | 19.51 | 9.7561 | 15 | 17.71642 | 0 |
| `pounce` | 2.625 | false | 33 | 1122 | 427.429 | 0.0 | 2.625 | 12 | 57.42 | 25.36 | 45 | 30.5 | 0 |
| `lookaround` | 4.3333 | false | 18 | 374 | 86.308 | 0.0 | 4.3333 | 7.52 | 15.31 | 11.24 | 5 | 14.8 | 0 |
| `sniffair` | 5.7917 | true | 112 | 4244 | 732.773 | 0.0 | 5.79 | 49.901 | 20.234 | 3.712 | 11.748 | 18.077 | 0 |
| `shakebody` | 4.3333 | true | 112 | 3483 | 803.775 | 0.0 | 4.33 | 12.777 | 18.822 | 15.419 | 12.943 | 16.936 | 0 |
| `roar` | 2.75 | true | 24 | 461 | 167.636 | 0.0 | 2.75 | 29.45446 | 24.96 | 40.49 | 36.89011 | 16.55085 | 0 |
| `speak` | 1.125 | false | 17 | 63 | 56.0 | 0.0 | 1.125 | 2.5 | 7.5 | 16 | 23.5 | 11 | 0 |
| `turnright` | — | hold_on_last_frame | 23 | 28 | — | 0.0 | 0.0 | 5 | 10 | 3.68972 | — | 10 | 0 |
| `turnleft` | — | hold_on_last_frame | 22 | 26 | — | 0.0 | 0.0 | 5 | 10 | 4.13145 | — | 10 | 0 |
| `nesting` | 2.5 | true | 17 | 73 | 29.2 | 0.0 | 2.5 | 2 | 0.60681 | 1.60186 | — | 0 | 18 |
| `sneeze` | 4.62 | true | 112 | 1918 | 415.152 | 0.0 | 4.62 | 13.317 | 22.038 | 16.406 | 23.135 | 14.599 | 0 |
| `eat1` | 4 | false | 33 | 716 | 179.0 | 0.0 | 4.0 | 31.68928 | 48.74 | — | 35.78513 | 25.20527 | 0 |
| `startled` | 3.7083 | true | 17 | 550 | 148.316 | 0.0 | 3.7083 | 11.25203 | 23.00441 | 16.07 | — | 7.31707 | 0 |
| `restidle` | — | hold_on_last_frame | 23 | 33 | — | 0.0 | 0.0 | 10 | 7 | — | — | 7.72 | 0 |
| `misc.idle` | 3.7083 | true | 17 | 550 | 148.316 | 0.0 | 3.7083 | 11.25203 | 23.00441 | 16.07 | — | 7.31707 | 0 |

## Dilophosaurus

```text
bone
  hips
    shoulders
      bicepRight
        forearmRight
          rightMiddleFinger
            rightIndexFinger
              clawIndexFingerR
            rightRingFinger
              clawRingFingerR
            clawMiddleFingerR
      bicepLeft
        forearmLeft
          leftMiddleFinger
            leftRingFinger
              clawRingFingerL
            leftIndexFinger
              clawIndexFingerL
            clawMiddleFingerL
      neck1
        neck2
          neck3
            neck4
              neck5
                head
                  crest1L
                    crest2L
                  crest1R
                    crest2R
                  head2
                    jawLower1
                      jawLower2
                        teethLowerLeft1
                        teethLowerRight1
                        jawLower3
                          jawLower4
                            teethLowerLeft2
                            teethLowerFront
                            teethLowerRight2
                            jawLower5
                              jawLower6
                                jawLower7
                                  throat7
                                    throat8
                      cheekLeft
                      cheekRight
                      jawLower1B
                      jawLower1C
                      jawLower1D
                  snout1
                    snout2
                      snout3
                        snout4
                  jawUpper1
                    jawUpper2
                      teethUpperLeft2
                      teethUpperFront
                      teethUpperRight2
                    teethUpperLeft1
                    teethUpperRight1
                  crest1LSorna
                    crest2LSorna
                    crest3LSorna
                  crest1RSorna
                    crest2RSorna
                    crest3RSorna
                  eye_Left
                  eye_Right
                  forehead
                frillRight1
                  frillRight2
                    frillRight3
                      frillRight4
                        frillRight5
                          frillRight6
                frillLeft1
                  frillLeft2
                    frillLeft3
                      frillLeft4
                        frillLeft5
                          frillLeft6
              throat5
          throat3
            throat4
              neckFlap1
                neckFlap2
        throat1
          throat2
      shoulderUnder
      chest
        belly1
    tail1
      tailLower
      tail2
        tail3
          tail4
    belly2
      pubis
  thighRight
    calfRight
      ankleRight
        footRight
  thighLeft
    calfLeft
      ankleLeft
        footLeft
```

- body/hips — hips
- neck — neck1, neck2, neck3, neck4, neck5
- head — head, head2
- jaw — jawLower1, jawLower2, jawLower3, jawLower4, jawLower5, jawLower6, jawLower7, jawLower1B, jawLower1C, jawLower1D, jawUpper1, jawUpper2
- tail — tail1, tail2, tail3, tail4

| Clip | Length (s) | Loop | Keyed bones | Keys | Keys/s | First (s) | Last (s) | Body/hips (°) | Neck (°) | Head (°) | Jaw (°) | Tail (°) | Skipped strings |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `move.walk` | 1.3333 | true | 30 | 530 | 397.51 | 0.0 | 1.3333 | 16.9 | 21.82 | 11.06 | — | 16.32 | 0 |
| `run` | 1 | true | 33 | 491 | 491.0 | 0.0 | 1.0 | 23.3 | 22.29 | 7.81 | — | 15.15 | 0 |
| `swim` | 1.6667 | true | 31 | 574 | 344.393 | 0.0 | 1.6667 | 8.8 | 22.87 | 7.71 | — | 17.32 | 0 |
| `attack1` | 0.9167 | false | 11 | 139 | 151.631 | 0.0 | 0.875 | 7.34 | 23.16 | 13.33 | 50.84 | — | 0 |
| `flinch` | 0.9167 | false | 24 | 352 | 383.986 | 0.0 | 0.9167 | 14.19 | 21.21942 | 39.45228 | — | 13.65 | 0 |
| `call` | 2.5 | false | 19 | 278 | 111.2 | 0.0 | 2.5 | 9 | 34 | 35 | 47.5 | 8.5 | 0 |
| `call2` | 1.75 | false | 16 | 236 | 134.857 | 0.0 | 1.75 | 15.90239 | 13.22609 | 23.99234 | 36.7305 | 27.52934 | 0 |
| `eat1` | 3.5833 | hold_on_last_frame | 26 | 776 | 216.56 | 0.0 | 3.5833 | 20 | 19 | 20.48609 | 28 | 15 | 0 |
| `drink` | 3.9583 | false | 20 | 1039 | 262.486 | 0.0 | 3.9583 | 21.71 | 40.21 | 56.25 | 42.92 | 19.37 | 0 |
| `spit` | 1.9167 | false | 28 | 442 | 230.605 | 0.0 | 1.9167 | 25 | 60.14441 | 47.5 | 79 | 26 | 0 |
| `dead` | 1.4167 | hold_on_last_frame | 31 | 562 | 396.697 | 0.0 | 1.4167 | 82.89963 | 26.56 | 22.16 | — | 31.04 | 0 |
| `head_shake` | 1.6458 | false | 16 | 360 | 218.739 | 0.0 | 1.625 | — | 13.48 | 25 | 17.3 | 5 | 0 |
| `speak` | 1.8575 | true | 12 | 204 | 109.825 | 0.0 | 1.875 | 9 | 8 | 15 | 12 | 14 | 0 |
| `speak2` | 1.5 | false | 7 | 29 | 19.333 | 0.0 | 1.5 | — | 13 | 16 | 23.5 | — | 0 |
| `sniffground` | 6.29 | true | 100 | 4221 | 671.065 | 0.0 | 6.25 | 22.138 | 28.417 | 7.921 | 0 | 23.489 | 0 |
| `sniffair` | 4.5417 | true | 100 | 3364 | 740.692 | 0.0 | 4.54 | 21.871 | 36.503 | 8 | 10.268 | 19.98 | 0 |
| `lookleft` | 0.4583 | hold_on_last_frame | 4 | 10 | 21.82 | 0.0 | 0.375 | — | 17 | 9 | — | — | 0 |
| `lookright` | 0.4583 | hold_on_last_frame | 4 | 10 | 21.82 | 0.0 | 0.375 | — | 17 | 9 | — | — | 0 |
| `scratch` | 4.625 | true | 100 | 2796 | 604.541 | 0.0 | 4.62 | 14.001 | 24.751 | 30.919 | 0 | 22.994 | 0 |
| `rest` | — | true | 0 | 0 | — | — | — | — | — | — | — | — | 0 |
| `misc.idle` | — | true | 0 | 0 | — | — | — | — | — | — | — | — | 0 |
| `restidle` | — | true | 0 | 0 | — | — | — | — | — | — | — | — | 0 |
| `sleep` | — | true | 0 | 0 | — | — | — | — | — | — | — | — | 0 |

## Triceratops

```text
Root
  hips
    Hipsbone
    body
      shoulder
        chest
          belly
            belly2
              tailUnder
        shoulder2
          neck1
            neck2
              head
                jawLower1
                  jawLower2
                    jawLowerUnder1
                      jawLowerUnder2
                        throat1
                          throat2
                            throat3
                    cheekLeft
                    jawLower3
                      jawLower4
                        beakLower1
                    cheekRight
                frillMiddleBack
                  frillMiddleBottom
                  frillRight1
                    frillRight2
                      frillRight3
                        frillSpikeSheetRight3
                      frillSpikeSheetRight2
                    frillSpikeSheetRight1
                  frillLeft1
                    frillLeft2
                      frillLeft3
                        frillSpikeSheetLeft3
                      frillSpikeSheetLeft2
                    frillSpikeSheetLeft1
                  frillSheet1
                jawUpper1
                  jawUpper2
                    beakUpperBase
                      beakUpper
                        beakUpper2
                snout1
                  snout2
                    hornNose1
                      hornNose2
                        hornNose3
                frillCheekLeft
                frillCheekRight
                hornLeftBase
                  hornLeftBottom1
                    hornLeftMiddle1
                      hornLeftTop1
                  hornLeftBottom2
                    hornLeftMiddle2
                      hornLeftTop2
                  hornLeftBottom3
                    hornLeftMiddle3
                      hornLeftTop3
                  hornLeftBottom4
                    hornLeftMiddle4
                      hornLeftTop4
                hornRightBase
                  hornRightBottom1
                    hornRightMiddle1
                      hornRightTop1
                  hornRightBottom2
                    hornRightMiddle2
                      hornRightTop2
                  hornRightBottom3
                    hornRightMiddle3
                      hornRightTop3
                  hornRightBottom4
                    hornRightMiddle4
                      hornRightTop4
            throat5
              throat4
    tail1
      tail2
        tail3
          tail4
  deltLeft
    bicepLeft
      forearmLeft
        footLeftFront
  thighRight
    calfRight
      ankleRight
        footRightRear
  thighLeft
    calfLeft
      ankleLeft
        footLeftRear
  deltRight
    bicepRight
      forearmRight
        footRightFront
```

- body/hips — hips, body
- neck — neck1, neck2
- head — head
- jaw — jawLower1, jawLower2, jawLower3, jawLower4, jawUpper1, jawUpper2
- tail — tail1, tail2, tail3, tail4

| Clip | Length (s) | Loop | Keyed bones | Keys | Keys/s | First (s) | Last (s) | Body/hips (°) | Neck (°) | Head (°) | Jaw (°) | Tail (°) | Skipped strings |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `move.walk` | 3 | true | 22 | 308 | 102.667 | 0.0 | 3.0 | 2.5 | — | — | — | 17.5 | 0 |
| `Sprint ` | 0.9167 | true | 30 | 252 | 274.899 | 0.0 | 0.9167 | 13.5 | 10 | 49.87 | 7.5 | 37.5 | 0 |
| `swim` | 4 | true | 34 | 44 | 11.0 | 0.0 | 0.0 | — | — | 0 | 0 | — | 68 |
| `drink` | 7.0833 | false | 15 | 548 | 77.365 | 0.0 | 7.0833 | 6.46875 | 8.61422 | 16.17166 | 12.5 | 2.17583 | 0 |
| `eat1` | 6.6667 | false | 12 | 226 | 33.9 | 0.0 | 6.6667 | 3 | 15 | 20.19 | 12.25 | — | 0 |
| `ram` | 0.9583 | true | 30 | 238 | 248.356 | 0.0 | 0.9583 | 21 | 15 | 57.96 | 12.5 | 37.5 | 0 |
| `ramwindup` | 2 | true | 11 | 59 | 29.5 | 0.0 | 2.0 | — | 0 | 0 | 0 | 0 | 70 |
| `speak` | 2.7917 | false | 6 | 33 | 11.821 | 0.0 | 2.7083 | — | 14 | 5.4883 | 12.25 | — | 0 |
| `call` | 2.25 | false | 27 | 191 | 84.889 | 0.0 | 2.25 | 3.52923 | — | 13.40982 | 25.5 | 12.77885 | 0 |
| `sniffground` | 6 | true | 25 | 956 | 159.333 | 0.0 | 6.0 | 2.2 | 27.36189 | 15 | 24 | 9 | 0 |
| `dead` | 2.25 | hold_on_last_frame | 28 | 1239 | 550.667 | 0.0 | 2.25 | 50.5945 | 13 | — | 24.03 | 22.66774 | 0 |
| `rest` | 2.294 | hold_on_last_frame | 32 | 447 | 194.856 | 0.0 | 2.2917 | 15 | 22.37616 | 30.69 | 23.17337 | 30.80833 | 0 |
| `lookleft` | 3.1977 | true | 2 | 41 | 12.822 | 0.0 | 3.2083 | — | 22 | — | — | — | 0 |
| `lookright` | 3.1977 | true | 2 | 41 | 12.822 | 0.0 | 3.2083 | — | 22 | — | — | — | 0 |
| `roar` | 3.5417 | true | 33 | 1086 | 306.632 | 0.0 | 2.9583 | 9 | 23.13931 | 30.29 | 26.31 | 34.43 | 0 |
| `headshake` | 3 | false | 4 | 96 | 32.0 | 0.0 | 3.0 | — | 16.19 | 32.07 | 2.5 | — | 0 |
| `sniffair` | 5 | false | 3 | 18 | 3.6 | 0.0 | 4.9167 | — | 17.43596 | 10.95328 | — | — | 0 |
| `attack2` | 1.0417 | false | 3 | 15 | 14.4 | 0.0 | 1.0 | — | 0 | 0 | — | — | 18 |
| `attack1` | 1 | true | 2 | 8 | 8.0 | 0.0 | 1.0 | — | 0 | 0 | — | — | 18 |
| `injured` | 3.1667 | false | 20 | 98 | 30.947 | 0.0 | 2.5833 | 2.5 | 27.49279 | 25.89557 | 20 | — | 0 |
| `misc.idle` | — | true | 0 | 0 | — | — | — | — | — | — | — | — | 0 |
| `restidle` | — | true | 0 | 0 | — | — | — | — | — | — | — | — | 0 |
| `getup` | — | true | 0 | 0 | — | — | — | — | — | — | — | — | 0 |

## Brachiosaurus

```text
Root
  hips
    Hips_Cube
    body
      body_breathing
      shoulder1
        shoulder1_breathing
        shoulder2
        chest
          ChestCubee
          belly
            belly2
        neck1
          neck2
            neck3
              neck4
                neck5
                  neck6
                    neck7
                      head1
                        jawUpper1
                          jawUpper2
                          teethUpper1
                        snout1
                          snout2
                            snout3
                              snout4
                        crestFemale1
                          crestFemale2
                            crestFemale4
                              crestFemale5
                        crestMale1
                          crestMale2
                            crestMale3
                              crestMale4
                        head2
                          jawLower1
                            jawLower2
                              jawLower12
                            throat1
                            teethLower1
                            cheekLeft
                            cheekRight
    tail1
      tail2
        tail3
          tail4
            tail5
    deltLeft
      bicepLeft
        forearmLeft
          footLeftFront
    deltRight
      bicepRight
        forearmRight
          footRightFront
  thighRight
    calfRight
      ankleRight
        footRightRear
  thighLeft
    calfLeft
      ankleLeft
        footLeftRear
```

- body/hips — hips, body
- neck — neck1, neck2, neck3, neck4, neck5, neck6, neck7
- head — head1, head2
- jaw — jawUpper1, jawUpper2, jawLower1, jawLower2, jawLower12
- tail — tail1, tail2, tail3, tail4, tail5

| Clip | Length (s) | Loop | Keyed bones | Keys | Keys/s | First (s) | Last (s) | Body/hips (°) | Neck (°) | Head (°) | Jaw (°) | Tail (°) | Skipped strings |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `misc.idle` | 8 | true | 29 | 31 | 3.875 | 0.0 | 0.0 | 0 | 0 | — | — | 0 | 37 |
| `idle2` | 5.0417 | false | 15 | 49 | 9.719 | 0.0 | 5.0417 | — | 13.6811 | 10.07687 | 22 | 10.25 | 0 |
| `move.walk` | 4.0417 | true | 37 | 368 | 91.051 | 0.0 | 4.0417 | 3 | 5 | 4.01797 | 2 | 5 | 7 |
| `run` | 2.7917 | true | 35 | 321 | 114.984 | 0.0 | 2.7917 | 2.5 | 20 | 3.02 | 15.5 | 22.5 | 12 |
| `swim` | — | true | 25 | 30 | — | 0.0 | 0.0 | — | 7.75 | 0 | 12 | — | 42 |
| `drink` | 20.72 | false | 36 | 5536 | 267.181 | 0.0 | 20.7083 | 22 | 56.16235 | 28 | 26 | 23 | 0 |
| `eatingtall2` | 6.4583 | true | 32 | 290 | 44.903 | 0.0 | 6.4583 | 2.5 | 16.39 | 35.03 | 27.5 | 21.02 | 0 |
| `eat1` | 6.82 | true | 12 | 775 | 113.636 | 0.0 | 6.8333 | — | 15.16333 | 18 | 26 | — | 0 |
| `shakehead` | 4.0417 | true | 14 | 448 | 110.844 | 0.0 | 4.0417 | 0.75 | 24.5 | 15.17 | 15 | — | 0 |
| `Stomp` | 3 | true | 33 | 344 | 114.667 | 0.0 | 3.0 | 20 | 19.89 | 12.5 | 22 | 22.5 | 2 |
| `attack1` | 3.7083 | true | 34 | 317 | 85.484 | 0.0 | 3.625 | 12.85 | 59.33492 | 67.5 | — | 63.94 | 0 |
| `Neck Attack2` | 2.2917 | true | 31 | 204 | 89.017 | 0.0 | 2.2917 | 10 | 54.94012 | 55 | — | 23.43 | 0 |
| `speak` | 2 | false | 5 | 14 | 7.0 | 0.0 | 2.0 | — | 0 | 0 | 0 | — | 8 |
| `roar` | 9.5 | true | 34 | 3752 | 394.947 | 0.0 | 9.5 | 42.36853 | 26 | 17 | 28 | 29 | 0 |
| `sniffair` | 10.0417 | true | 12 | 542 | 53.975 | 0.0 | 10.0417 | — | 13.97 | 18.68 | 12.5 | — | 0 |
| `call` | 4.0432 | true | 11 | 453 | 112.04 | 0.0 | 4.0417 | — | 20 | 21.46 | 35.25196 | — | 0 |
| `flinch` | 3.125 | false | 20 | 214 | 68.48 | 0.0 | 3.125 | 14.19 | 21.21942 | 39.45228 | — | 16 | 0 |
| `rest2` | 6.5833 | hold_on_last_frame | 34 | 213 | 32.355 | 0.0 | 7.0 | 21 | 15.41497 | 13.86921 | — | 22.89609 | 3 |
| `getup` | 7 | hold_on_last_frame | 34 | 206 | 29.429 | 0.0 | 7.0 | 21 | 15.41497 | 13.86921 | — | 17.98808 | 1 |
| `rest` | 8.25 | hold_on_last_frame | 35 | 230 | 27.879 | 0.0 | 8.0417 | 21 | 65.02031 | 13.86921 | — | 22.89609 | 3 |
| `restidle` | 1 | true | 35 | 55 | 55.0 | 0.0 | 0.0 | 21 | 65.02031 | 13.86921 | — | 15.15823 | 0 |
| `dead` | 8.25 | hold_on_last_frame | 35 | 230 | 27.879 | 0.0 | 8.0417 | 21 | 65.02031 | 13.86921 | — | 22.89609 | 3 |
| `tailwhip` | 2.5 | true | 35 | 2240 | 896.0 | 0.0 | 2.5 | 7.5 | 29.04 | — | — | 36.83 | 0 |
| `sniffground` | 14.7083 | true | 37 | 632 | 42.969 | 0.0 | 14.9167 | 14.5 | 77.7 | 18.68 | 12.5 | 27.92 | 0 |
| `Drinking2` | 21.7917 | true | 34 | 590 | 27.075 | 0.0 | 21.7917 | 15 | 57.5 | 77.76 | 30 | 27.92 | 0 |
| `lookright` | 9.625 | false | 14 | 45 | 4.675 | 0.0 | 9.625 | — | 13.6811 | 10.07687 | — | 10.25 | 0 |
| `lookleft` | 9.625 | false | 14 | 45 | 4.675 | 0.0 | 9.625 | — | 13.6811 | 10.0769 | — | 10.25 | 0 |
| `lowlevellookleft` | 13 | false | 24 | 134 | 10.308 | 0.0 | 13.0 | 10 | 38.8356 | 37.38684 | — | 13.14576 | 0 |
| `lowlevellookright` | 13 | false | 24 | 134 | 10.308 | 0.0 | 13.0 | 10 | 38.8356 | 37.38684 | — | 13.14576 | 0 |

## Gallimimus

```text
root
  hips
    tail1
      tail2
        tail3
          tail4
    chest
      chestLower
      belly1
        belly2
          lowerbody
            pubis
            undertail
      armRight1
        armRight2
          rightArmMiddleFinger
            rightArmInnerFinger
              rightArmInnerClaw
            rightArmOuterFinger
              rightArmOuterClaw
            rightArmMiddleClaw
      armLeft1
        armLeft2
          leftArmMiddleFinger
            leftArmInnerFinger
              leftArmInnerClaw
            leftArmOuterFinger
              leftArmOuterClaw
            leftArmMiddleClaw
      neck1
        throat1
        neck2
          neck3
            neck4
              neck5
                neck6
                  neck7
                    neck8
                      head
                        HeadLower
                          jawLower1
                            jawLower2
                              jawLower3
                                jawLower4
                                  jawLower5
                                    jawLower6
                                      jawLower6Support
                                      dewalp1
                                        dewalp2
                                          dewalp3
                                            dewalp4
                            cheekRight
                            cheekLeft
                        jawUpper1
                          jawUpper2
                            snout1
                              snout2
                                snout3
                                  snout4
  legUpperLeft
    legMiddleLeft
      legLowerLeft
        footLeft
  legUpperRight
    legMiddleRight
      legLowerRight
        footRight
```

- body/hips — hips
- neck — neck1, neck2, neck3, neck4, neck5, neck6, neck7, neck8
- head — head, HeadLower
- jaw — jawLower1, jawLower2, jawLower3, jawLower4, jawLower5, jawLower6, jawUpper1, jawUpper2
- tail — tail1, tail2, tail3, tail4

| Clip | Length (s) | Loop | Keyed bones | Keys | Keys/s | First (s) | Last (s) | Body/hips (°) | Neck (°) | Head (°) | Jaw (°) | Tail (°) | Skipped strings |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `move.walk` | 1.875 | true | 29 | 402 | 214.4 | 0.0 | 1.875 | 3.5 | 13 | 8 | — | 7 | 0 |
| `run` | 0.7917 | true | 67 | 994 | 1255.526 | 0.0 | 0.79 | 12.767 | 33.655 | 11.92 | 0 | 19.455 | 0 |
| `swim` | 1.5 | true | 32 | 173 | 115.333 | 0.0 | 1.5 | 12.6 | 10.8 | 14.4 | 8.99749 | 29 | 0 |
| `attack1` | 1.0417 | false | 22 | 142 | 136.316 | 0.0 | 0.9167 | 7.34 | 23.16 | 13.33 | 50.84 | 23 | 0 |
| `attack2` | 0.8333 | false | 33 | 203 | 243.61 | 0.0 | 0.8333 | 53.5 | 44 | 6 | 34 | 24.13644 | 0 |
| `calling` | 2.625 | false | 30 | 158 | 60.19 | 0.0 | 2.625 | 6 | 15.5 | 26 | 49 | 22 | 0 |
| `misc.idle` | — | true | 8 | 8 | — | 0.0 | 0.0 | 0 | 0 | 0 | — | 0 | 11 |
| `rest` | — | true | 8 | 8 | — | 0.0 | 0.0 | 0 | 0 | 0 | — | 0 | 11 |
| `restidle` | — | true | 8 | 8 | — | 0.0 | 0.0 | 0 | 0 | 0 | — | 0 | 11 |
| `lookright` | 2.375 | false | 20 | 79 | 33.263 | 0.0 | 2.375 | 10 | 15 | 15 | — | 13 | 0 |
| `lookleft` | 2.375 | false | 20 | 79 | 33.263 | 0.0 | 2.375 | 10 | 15 | 15 | — | 13 | 0 |
| `sentry` | 4.74 | hold_on_last_frame | 67 | 522 | 110.127 | 0.0 | 4.75 | 19.519 | 22.443 | 18.891 | 0 | 42.97199 | 0 |
| `sniffair` | 7.88 | true | 67 | 5221 | 662.563 | 0.0 | 7.88 | 29.088 | 30.745 | 2.43 | 4.673 | 16.09 | 0 |
| `flinch` | 1.2083 | false | 30 | 439 | 363.32 | 0.0 | 1.2083 | 14.19 | 21.21942 | 39.45228 | — | 13.65 | 0 |
| `startled` | 3.7083 | true | 17 | 550 | 148.316 | 0.0 | 3.7083 | 11.25203 | 23.00441 | 16.07 | — | 7.31707 | 0 |
| `drink` | 5 | true | 34 | 2338 | 467.6 | 0.0 | 5.0 | 34.142 | 35.95 | 15.794 | — | 9.996 | 0 |
