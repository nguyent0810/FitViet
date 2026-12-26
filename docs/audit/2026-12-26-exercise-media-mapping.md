# Exercise media: licensed sources mapping (2026-12-26)

Replaces the 310 free-exercise-db photos (images not public domain, see `2026-12-26-free-sources.md`).

> **Update (w4-generated-media):** the 131 exercises that still showed the placeholder after the P1-7 expansion
> (272 exercises, 141 with Everkinetic drawings) now use FitViet's own drawings, `gen_<exercise>_1/2.webp`,
> made with the figure generator in `tools/exercise-media/generated` (own work, licence "Own work (FitViet)").
> Review sheets: `docs/ui/w4-generated-media/`. The tables below still describe the Everkinetic mapping.

## Policy

- Sources: wger.de public API (`/api/v2/exerciseinfo/`, `/exerciseimage/`, `/video/`, `/license/`, fetched 2026-12-26) and, where wger has no usable image, the same Everkinetic artwork from github.com/everkinetic/data (repo LICENSE.md: CC BY-SA 4.0; artwork by Greg Priday, everkinetic.com).
- Accepted licences: CC0, CC BY, CC BY-SA (any version). wger reported only CC BY-SA 3.0/4.0 and CC0 for images.
- **Provenance filter (stricter than the licence field):** only images credited to Everkinetic (or the Everkinetic series uploaded without an author name) and wger.de's own drawings are used. Rejected, although wger lists them with a CC licence:
  - all AI-generated images (`is_ai_generated`),
  - 6 images credited "yuhonas/free-exercise-db" and marked CC0 on wger: they are the same non-public-domain photos being removed,
  - images whose `license_derivative_source_url` points at commercial sites (workoutguru.fit, fitnessvolt.com, simplyfitness.com, docteur-fitness.com),
  - all other user uploads. A visual check found many of them copied from commercial or stock sources (HOIST © notice, Healthwise ©, Physiotools ©, weighttraining.guide watermark, stock vector art, a brand logo), so the CC licence claimed for user uploads cannot be relied on without per-file verification.
- Exercises without an accepted image show the app's existing no-photo placeholder (the media box placeholder and the initial-letter thumbnail).
- Every shipped file is modified (crop, scale, canvas, WebP), recorded as `modified: true` with the change description in `app/src/main/assets/credits/exercise_media.json`.

## Counts

- App exercises: 155
- With licensed images: **86** (35 from wger.de, 51 from everkinetic/data); exact movement match 75, close variant 11
- Without image (placeholder): **69**
- Image files shipped: 164 (some files are shared by two or three exercises)
- Exercises with a wger video candidate (for a later wave, not shipped): 53

## Mapped exercises

| App exercise (EN / VI) | Source exercise | Match | Images used | Licence | Author |
|---|---|---|---|---|---|
| Barbell Bench Press / Đẩy ngực tạ đòn | [wger 73](https://wger.de/en/exercise/73/view/) Bench Press | exact | [wger_68](https://wger.de/media/exercise-images/192/Bench-press-1.png), [wger_70](https://wger.de/media/exercise-images/192/Bench-press-2.png) | CC BY-SA 3.0 | Everkinetic |
| Dumbbell Shoulder Press / Đẩy vai tạ đơn | [wger 567](https://wger.de/en/exercise/567/view/) Shoulder Press, Dumbbells | exact | [wger_173](https://wger.de/media/exercise-images/123/dumbbell-shoulder-press-large-1.png), [wger_174](https://wger.de/media/exercise-images/123/dumbbell-shoulder-press-large-2.png) | CC BY-SA 3.0 | Everkinetic |
| Cable Fly / Cable fly | [wger 323](https://wger.de/en/exercise/323/view/) Cable Cross-over | exact | [wger_128](https://wger.de/media/exercise-images/71/Cable-crossover-1.png), [wger_127](https://wger.de/media/exercise-images/71/Cable-crossover-2.png) | CC BY-SA 3.0 | Everkinetic |
| Lateral Raise / Lateral raise | [wger 348](https://wger.de/en/exercise/348/view/) Lateral Raises | exact | [wger_178](https://wger.de/media/exercise-images/148/lateral-dumbbell-raises-large-1.png), [wger_177](https://wger.de/media/exercise-images/148/lateral-dumbbell-raises-large-2.png) | CC BY-SA 3.0 | Everkinetic |
| Barbell Squat / Squat tạ đòn | Everkinetic 0122 | exact | [ek_0122_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0122-relaxation.png), [ek_0122_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0122-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Barbell Deadlift / Deadlift tạ đòn | Everkinetic 0099 | exact | [ek_0099_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0099-relaxation.png), [ek_0099_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0099-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Bent Over Barbell Row / Row tạ đòn cúi người | [wger 83](https://wger.de/en/exercise/83/view/) Bent Over Rowing | exact | [wger_84](https://wger.de/media/exercise-images/109/Barbell-rear-delt-row-1.png), [wger_90](https://wger.de/media/exercise-images/109/Barbell-rear-delt-row-2.png) | CC BY-SA 3.0 | Everkinetic |
| Barbell Curl / Cuốn tay trước tạ đòn | [wger 91](https://wger.de/en/exercise/91/view/) Biceps Curls With Barbell | exact | [wger_27](https://wger.de/media/exercise-images/74/Bicep-curls-1.png), [wger_28](https://wger.de/media/exercise-images/74/Bicep-curls-2.png) | CC BY-SA 3.0 | Everkinetic |
| Triceps Pushdown / Đẩy cáp tay sau | Everkinetic 0205 | exact | [ek_0205_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0205-relaxation.png), [ek_0205_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0205-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Leg Press / Đạp đùi máy | Everkinetic 0127 | exact | [ek_0127_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0127-relaxation.png), [ek_0127_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0127-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Dumbbell Lunges / Lunge tạ đơn | Everkinetic 0115 | exact | [ek_0115_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0115-relaxation.png), [ek_0115_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0115-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Crunches / Gập bụng | [wger 167](https://wger.de/en/exercise/167/view/) Crunches | exact | [wger_3](https://wger.de/media/exercise-images/91/Crunches-1.png), [wger_4](https://wger.de/media/exercise-images/91/Crunches-2.png) | CC BY-SA 3.0 | Everkinetic, Everkinetic (series, author field empty) |
| Pushups / Hít đất | Everkinetic 0077 | exact | [ek_0077_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0077-relaxation.png), [ek_0077_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0077-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Barbell Glute Bridge / Cầu mông tạ đòn | Everkinetic 0109 | variant | [ek_0109_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0109-relaxation.png), [ek_0109_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0109-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Single Leg Glute Bridge / Cầu mông một chân | Everkinetic 0109 | variant | [ek_0109_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0109-relaxation.png), [ek_0109_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0109-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Butt Lift (Bridge) / Cầu mông cơ bản | Everkinetic 0109 | exact | [ek_0109_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0109-relaxation.png), [ek_0109_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0109-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| One-Legged Cable Kickback / Đá mông cáp một chân | Everkinetic 0112 | exact | [ek_0112_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0112-relaxation.png), [ek_0112_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0112-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Step-up with Knee Raise / Bước lên bục nâng gối | Everkinetic 0137 | variant | [ek_0137_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0137-relaxation.png), [ek_0137_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0137-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Dumbbell Bicep Curl / Cuốn tay trước tạ đơn | [wger 92](https://wger.de/en/exercise/92/view/) Biceps Curls With Dumbbell | exact | [wger_23](https://wger.de/media/exercise-images/81/Biceps-curl-1.png), [wger_24](https://wger.de/media/exercise-images/81/Biceps-curl-2.png) | CC BY-SA 3.0 | Everkinetic |
| Hammer Curls / Cuốn tay trước kiểu búa | [wger 272](https://wger.de/en/exercise/272/view/) Hammer Curls | exact | [wger_47](https://wger.de/media/exercise-images/86/Bicep-hammer-curl-1.png), [wger_48](https://wger.de/media/exercise-images/86/Bicep-hammer-curl-2.png) | CC BY-SA 3.0 | Everkinetic |
| Concentration Curls / Cuốn tay trước tập trung | Everkinetic 0220 | exact | [ek_0220_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0220-relaxation.png), [ek_0220_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0220-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Incline Dumbbell Curl / Cuốn tay trước ghế nghiêng | Everkinetic 0214 | exact | [ek_0214_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0214-relaxation.png), [ek_0214_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0214-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Preacher Curl / Cuốn tay trước ghế Scott | [wger 465](https://wger.de/en/exercise/465/view/) Preacher Curls | exact | [wger_93](https://wger.de/media/exercise-images/193/Preacher-curl-3-1.png), [wger_94](https://wger.de/media/exercise-images/193/Preacher-curl-3-2.png) | CC BY-SA 3.0 | Everkinetic |
| EZ-Bar Curl / Cuốn tay trước thanh EZ | Everkinetic 0226 | exact | [ek_0226_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0226-relaxation.png), [ek_0226_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0226-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Cable Hammer Curls - Rope Attachment / Cuốn tay trước cáp kiểu búa | [wger 275](https://wger.de/en/exercise/275/view/) Hammercurls on Cable | exact | [wger_51](https://wger.de/media/exercise-images/138/Hammer-curls-with-rope-1.png), [wger_52](https://wger.de/media/exercise-images/138/Hammer-curls-with-rope-2.png) | CC BY-SA 3.0 | Everkinetic |
| Standing Biceps Cable Curl / Cuốn tay trước cáp đứng | [wger 95](https://wger.de/en/exercise/95/view/) Biceps Curl With Cable | exact | [wger_19](https://wger.de/media/exercise-images/129/Standing-biceps-curl-1.png), [wger_20](https://wger.de/media/exercise-images/129/Standing-biceps-curl-2.png) | CC BY-SA 3.0 | Everkinetic |
| Machine Bicep Curl / Cuốn tay trước trên máy | Everkinetic 0253 | exact | [ek_0253_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0253-relaxation.png), [ek_0253_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0253-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Zottman Curl / Cuốn tay trước Zottman | Everkinetic 0251 | exact | [ek_0251_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0251-relaxation.png), [ek_0251_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0251-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Close-Grip EZ Bar Curl / Cuốn tay trước thanh EZ tay hẹp | Everkinetic 0218 | exact | [ek_0218_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0218-relaxation.png), [ek_0218_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0218-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Reverse Barbell Curl / Cuốn tay trước tạ đòn úp tay | Everkinetic 0257 | variant | [ek_0257_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0257-relaxation.png), [ek_0257_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0257-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Triceps Pushdown - Rope Attachment / Đẩy cáp tay sau dây thừng | Everkinetic 0206 | exact | [ek_0206_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0206-relaxation.png), [ek_0206_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0206-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Close-Grip Barbell Bench Press / Đẩy ngực tạ đòn tay hẹp | [wger 76](https://wger.de/en/exercise/76/view/) Bench Press Narrow Grip | exact | [wger_15](https://wger.de/media/exercise-images/88/Narrow-grip-bench-press-1.png), [wger_16](https://wger.de/media/exercise-images/88/Narrow-grip-bench-press-2.png) | CC BY-SA 3.0 | Everkinetic |
| EZ-Bar Skullcrusher / Ép tạ tay sau nằm | [wger 246](https://wger.de/en/exercise/246/view/) Skullcrusher SZ-bar | exact | [wger_60](https://wger.de/media/exercise-images/84/Lying-close-grip-triceps-press-to-chin-1.png), [wger_61](https://wger.de/media/exercise-images/84/Lying-close-grip-triceps-press-to-chin-2.png) | CC BY-SA 3.0 | Everkinetic |
| Bench Dips / Dip tay sau trên ghế | [wger 197](https://wger.de/en/exercise/197/view/) Dips Between Two Benches | exact | [wger_35](https://wger.de/media/exercise-images/83/Bench-dips-1.png), [wger_36](https://wger.de/media/exercise-images/83/Bench-dips-2.png) | CC BY-SA 3.0 | Everkinetic |
| Dips - Triceps Version / Dip tập trung tay sau | Everkinetic 0172 | exact | [ek_0172_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0172-relaxation.png), [ek_0172_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0172-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Standing Dumbbell Triceps Extension / Đẩy tạ đơn tay sau qua đầu | Everkinetic 0198 | exact | [ek_0198_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0198-relaxation.png), [ek_0198_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0198-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Tricep Dumbbell Kickback / Đá tạ đơn tay sau | Everkinetic 0204 | exact | [ek_0204_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0204-relaxation.png), [ek_0204_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0204-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Lying Dumbbell Tricep Extension / Ép tạ đơn tay sau nằm | Everkinetic 0181 | exact | [ek_0181_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0181-relaxation.png), [ek_0181_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0181-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Machine Triceps Extension / Đẩy tay sau trên máy | Everkinetic 0210 | exact | [ek_0210_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0210-relaxation.png), [ek_0210_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0210-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Dip Machine / Dip trên máy | Everkinetic 0171 | exact | [ek_0171_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0171-relaxation.png), [ek_0171_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0171-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Barbell Shoulder Press / Đẩy vai tạ đòn | [wger 566](https://wger.de/en/exercise/566/view/) Shoulder Press, Barbell | exact | [wger_171](https://wger.de/media/exercise-images/119/seated-barbell-shoulder-press-large-1.png), [wger_172](https://wger.de/media/exercise-images/119/seated-barbell-shoulder-press-large-2.png) | CC BY-SA 3.0 | Everkinetic |
| Seated Barbell Military Press / Đẩy vai tạ đòn ngồi sau gáy | [wger 566](https://wger.de/en/exercise/566/view/) Shoulder Press, Barbell | exact | [wger_171](https://wger.de/media/exercise-images/119/seated-barbell-shoulder-press-large-1.png), [wger_172](https://wger.de/media/exercise-images/119/seated-barbell-shoulder-press-large-2.png) | CC BY-SA 3.0 | Everkinetic |
| Front Dumbbell Raise / Nâng tạ đơn trước vai | Everkinetic 0033 | exact | [ek_0033_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0033-relaxation.png), [ek_0033_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0033-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Reverse Flyes / Bay ngược vai sau | Everkinetic 0032 | variant | [ek_0032_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0032-relaxation.png), [ek_0032_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0032-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Cable Rear Delt Fly / Bay cáp vai sau | Everkinetic 0017 | variant | [ek_0017_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0017-relaxation.png), [ek_0017_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0017-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Upright Barbell Row / Kéo tạ đòn thẳng đứng | Everkinetic 0014 | exact | [ek_0014_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0014-relaxation.png), [ek_0014_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0014-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Front Cable Raise / Nâng cáp trước vai | Everkinetic 0008 | exact | [ek_0008_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0008-relaxation.png), [ek_0008_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0008-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Seated Side Lateral Raise / Nâng tạ đơn sang ngang ngồi | [wger 348](https://wger.de/en/exercise/348/view/) Lateral Raises | variant | [wger_178](https://wger.de/media/exercise-images/148/lateral-dumbbell-raises-large-1.png), [wger_177](https://wger.de/media/exercise-images/148/lateral-dumbbell-raises-large-2.png) | CC BY-SA 3.0 | Everkinetic |
| Reverse Crunch / Gập bụng ngược | [wger 377](https://wger.de/en/exercise/377/view/) Leg Raises, Lying | variant | [wger_140](https://wger.de/media/exercise-images/125/Leg-raises-1.png), [wger_139](https://wger.de/media/exercise-images/125/Leg-raises-2.png) | CC BY-SA 3.0 | Everkinetic |
| Cable Crunch / Gập bụng cáp quỳ | Everkinetic 0288 | variant | [ek_0288_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0288-relaxation.png), [ek_0288_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0288-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Side Bridge / Plank nghiêng | Everkinetic 0113 | exact | [ek_0113_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0113-relaxation.png), [ek_0113_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0113-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Air Bike / Đạp xe đạp trên không | Everkinetic 0284 | exact | [ek_0284_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0284-relaxation.png), [ek_0284_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0284-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Ab Roller / Lăn bánh xe bụng | Everkinetic 0286 | exact | [ek_0286_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0286-relaxation.png), [ek_0286_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0286-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Decline Crunch / Gập bụng ghế dốc | [wger 171](https://wger.de/en/exercise/171/view/) Incline Crunches | exact | [wger_135](https://wger.de/media/exercise-images/56/Decline-crunch-1.png), [wger_136](https://wger.de/media/exercise-images/56/Decline-crunch-2.png) | CC BY-SA 3.0 | Everkinetic |
| Barbell Incline Bench Press - Medium Grip / Đẩy ngực tạ đòn ghế nghiêng | [wger 538](https://wger.de/en/exercise/538/view/) Incline Bench Press - Barbell | exact | [wger_129](https://wger.de/media/exercise-images/41/Incline-bench-press-1.png), [wger_130](https://wger.de/media/exercise-images/41/Incline-bench-press-2.png) | CC BY-SA 3.0 | Everkinetic |
| Decline Barbell Bench Press / Đẩy ngực tạ đòn ghế dốc xuống | [wger 185](https://wger.de/en/exercise/185/view/) Decline Bench Press Barbell | exact | [wger_115](https://wger.de/media/exercise-images/100/Decline-bench-press-1.png), [wger_116](https://wger.de/media/exercise-images/100/Decline-bench-press-2.png) | CC BY-SA 3.0 | Everkinetic |
| Dumbbell Bench Press / Đẩy ngực tạ đơn | [wger 75](https://wger.de/en/exercise/75/view/) Benchpress Dumbbells | exact | [wger_113](https://wger.de/media/exercise-images/97/Dumbbell-bench-press-1.png), [wger_114](https://wger.de/media/exercise-images/97/Dumbbell-bench-press-2.png) | CC BY-SA 3.0 | Everkinetic |
| Incline Dumbbell Press / Đẩy ngực tạ đơn ghế nghiêng | [wger 537](https://wger.de/en/exercise/537/view/) Incline Bench Press - Dumbbell | exact | [wger_105](https://wger.de/media/exercise-images/16/Incline-press-1.png), [wger_106](https://wger.de/media/exercise-images/16/Incline-press-2.png) | CC BY-SA 3.0 | Everkinetic |
| Decline Dumbbell Bench Press / Đẩy ngực tạ đơn ghế dốc xuống | Everkinetic 0052 | exact | [ek_0052_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0052-relaxation.png), [ek_0052_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0052-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Dumbbell Flyes / Bay ngực tạ đơn | Everkinetic 0056 | exact | [ek_0056_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0056-relaxation.png), [ek_0056_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0056-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Incline Dumbbell Flyes / Bay ngực tạ đơn ghế nghiêng | Everkinetic 0062 | exact | [ek_0062_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0062-relaxation.png), [ek_0062_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0062-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Machine Bench Press / Đẩy ngực trên máy | Everkinetic 0066 | exact | [ek_0066_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0066-relaxation.png), [ek_0066_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0066-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Butterfly / Ép ngực trên máy (Butterfly) | [wger 135](https://wger.de/en/exercise/135/view/) Butterfly | exact | [wger_112](https://wger.de/media/exercise-images/98/Butterfly-machine-1.png), [wger_111](https://wger.de/media/exercise-images/98/Butterfly-machine-2.png) | CC BY-SA 3.0 | Everkinetic |
| Dips - Chest Version / Dip tập trung ngực | Everkinetic 0054 | exact | [ek_0054_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0054-relaxation.png), [ek_0054_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0054-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Flat Bench Cable Flyes / Bay ngực cáp nằm | Everkinetic 0057 | exact | [ek_0057_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0057-relaxation.png), [ek_0057_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0057-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Pullups / Kéo xà | Everkinetic 0087 | exact | [ek_0087_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0087-relaxation.png), [ek_0087_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0087-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Chin-Up / Kéo xà ngửa tay | [wger 152](https://wger.de/en/exercise/152/view/) Chin Up | exact | [wger_73](https://wger.de/media/exercise-images/152/6c1a7459-266d-491a-bd50-7cbaea2bc771.png), [wger_75](https://wger.de/media/exercise-images/152/b2c5a9f9-8beb-41f7-841c-9664d22a427e.png) | CC BY-SA 3.0 | Everkinetic |
| Seated Cable Rows / Kéo cáp ngồi | [wger 394](https://wger.de/en/exercise/394/view/) Long-Pulley (low Row) | exact | [wger_144](https://wger.de/media/exercise-images/143/Cable-seated-rows-1.png), [wger_143](https://wger.de/media/exercise-images/143/Cable-seated-rows-2.png) | CC BY-SA 3.0 | Everkinetic |
| T-Bar Row with Handle / Row chữ T | [wger 513](https://wger.de/en/exercise/513/view/) Rowing, T-bar | exact | [wger_77](https://wger.de/media/exercise-images/106/T-bar-row-1.png), [wger_79](https://wger.de/media/exercise-images/106/T-bar-row-2.png) | CC BY-SA 3.0 | Everkinetic |
| Close-Grip Front Lat Pulldown / Kéo xô cáp tay hẹp | Everkinetic 0096 | variant | [ek_0096_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0096-relaxation.png), [ek_0096_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0096-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Barbell Shrug / Nhún vai tạ đòn | [wger 571](https://wger.de/en/exercise/571/view/) Shrugs, Barbells | exact | [wger_43](https://wger.de/media/exercise-images/150/Barbell-shrugs-1.png), [wger_44](https://wger.de/media/exercise-images/150/Barbell-shrugs-2.png) | CC BY-SA 3.0 | Everkinetic |
| Dumbbell Shrug / Nhún vai tạ đơn | [wger 572](https://wger.de/en/exercise/572/view/) Shrugs, Dumbbells | exact | [wger_40](https://wger.de/media/exercise-images/151/Dumbbell-shrugs-1.png), [wger_39](https://wger.de/media/exercise-images/151/Dumbbell-shrugs-2.png) | CC BY-SA 3.0 | Everkinetic |
| Hyperextensions (Back Extensions) / Ưỡn lưng trên ghế | [wger 301](https://wger.de/en/exercise/301/view/) Hyperextensions | exact | [wger_11](https://wger.de/media/exercise-images/128/Hyperextensions-1.png), [wger_12](https://wger.de/media/exercise-images/128/Hyperextensions-2.png) | CC BY-SA 3.0 | Everkinetic |
| Rack Pulls / Kéo tạ từ giá đỡ (Rack Pull) | [wger 484](https://wger.de/en/exercise/484/view/) Rack Deadlift | exact | [wger_146](https://wger.de/media/exercise-images/161/Dead-lifts-1.png), [wger_145](https://wger.de/media/exercise-images/161/Dead-lifts-2.png) | CC BY-SA 3.0 | Everkinetic |
| Inverted Row / Row treo ngang (Inverted Row) | Everkinetic 0086 | exact | [ek_0086_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0086-relaxation.png), [ek_0086_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0086-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Front Squat (Clean Grip) / Squat trước tạ đòn | [wger 257](https://wger.de/en/exercise/257/view/) Front Squats | exact | [wger_149](https://wger.de/media/exercise-images/191/Front-squat-1-857x1024.png), [wger_150](https://wger.de/media/exercise-images/191/Front-squat-2-857x1024.png) | CC BY-SA 3.0 | Everkinetic |
| Goblet Squat / Squat ôm tạ ấm (Goblet Squat) | Everkinetic 0130 | variant | [ek_0130_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0130-relaxation.png), [ek_0130_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0130-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Barbell Lunge / Lunge tạ đòn | Everkinetic 0114 | exact | [ek_0114_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0114-relaxation.png), [ek_0114_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0114-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Leg Extensions / Duỗi đùi trên máy | Everkinetic 0142 | exact | [ek_0142_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0142-relaxation.png), [ek_0142_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0142-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Lying Leg Curls / Gập đùi sau nằm sấp | [wger 365](https://wger.de/en/exercise/365/view/) Leg Curls (laying) | exact | [wger_179](https://wger.de/media/exercise-images/154/lying-leg-curl-machine-large-1.png), [wger_180](https://wger.de/media/exercise-images/154/lying-leg-curl-machine-large-2.png) | CC BY-SA 3.0 | Everkinetic |
| Seated Leg Curl / Gập đùi sau ngồi | [wger 366](https://wger.de/en/exercise/366/view/) Leg Curls (sitting) | exact | [wger_181](https://wger.de/media/exercise-images/117/seated-leg-curl-large-1.png), [wger_182](https://wger.de/media/exercise-images/117/seated-leg-curl-large-2.png) | CC BY-SA 3.0 | Everkinetic |
| Romanian Deadlift / Deadlift kiểu Romania | Everkinetic 0118 | exact | [ek_0118_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0118-relaxation.png), [ek_0118_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0118-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Standing Calf Raises / Nhón gót đứng trên máy | Everkinetic 0282 | exact | [ek_0282_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0282-relaxation.png), [ek_0282_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0282-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Seated Calf Raise / Nhón gót ngồi trên máy | Everkinetic 0279 | exact | [ek_0279_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0279-relaxation.png), [ek_0279_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0279-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Thigh Abductor / Mở đùi trên máy | Everkinetic 0156 | exact | [ek_0156_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0156-relaxation.png), [ek_0156_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0156-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |
| Thigh Adductor / Khép đùi trên máy | Everkinetic 0157 | exact | [ek_0157_relaxation](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0157-relaxation.png), [ek_0157_tension](https://raw.githubusercontent.com/everkinetic/data/main/dist/png/0157-tension.png) | CC BY-SA 4.0 | Greg Priday (Everkinetic) |

## Unmapped exercises (placeholder shown)

| App exercise (EN / VI) | Muscle group | Note |
|---|---|---|
| Wide-Grip Lat Pulldown / Kéo xô cáp tay rộng | BACK | wger video exists |
| Barbell Hip Thrust / Đẩy hông tạ đòn | GLUTEUS | wger video exists |
| Glute Kickback / Đá mông sau | GLUTEUS |  |
| Physioball Hip Bridge / Cầu mông trên bóng tập | GLUTEUS |  |
| Pull Through / Kéo cáp qua đùi | GLUTEUS |  |
| Hip Extension with Bands / Duỗi hông dây kháng lực | GLUTEUS |  |
| Cable Wrist Curl / Cuốn cổ tay cáp | FOREARM |  |
| Palms-Up Barbell Wrist Curl Over A Bench / Cuốn cổ tay tạ đòn ngửa tay | FOREARM |  |
| Palms-Down Wrist Curl Over A Bench / Cuốn cổ tay tạ đòn úp tay | FOREARM |  |
| Seated Dumbbell Palms-Up Wrist Curl / Cuốn cổ tay tạ đơn ngửa tay | FOREARM |  |
| Seated Dumbbell Palms-Down Wrist Curl / Cuốn cổ tay tạ đơn úp tay | FOREARM |  |
| Wrist Roller / Cuốn dây cổ tay | FOREARM |  |
| Plate Pinch / Kẹp đĩa tạ | FOREARM |  |
| Finger Curls / Cuốn ngón tay tạ đòn | FOREARM |  |
| Rickshaw Carry / Vác khung đi bộ | FOREARM |  |
| Clean and Jerk / Cử tạ giật đẩy | FUNCTIONAL |  |
| Clean / Cử tạ giật (Clean) | FUNCTIONAL |  |
| Snatch / Cử tạ thẳng (Snatch) | FUNCTIONAL |  |
| Hang Clean / Clean từ đùi (Hang Clean) | FUNCTIONAL |  |
| Sled Push / Đẩy xe tạ | FUNCTIONAL |  |
| Tire Flip / Lật lốp xe | FUNCTIONAL |  |
| Sandbag Load / Vác bao cát lên bục | FUNCTIONAL |  |
| Atlas Stones / Nâng đá tạ | FUNCTIONAL |  |
| Yoke Walk / Vác giàn yoke đi bộ | FUNCTIONAL |  |
| Farmer's Walk / Vác tạ đi bộ (Farmer's Walk) | FUNCTIONAL |  |
| Running, Treadmill / Chạy bộ trên máy | CARDIO |  |
| Walking, Treadmill / Đi bộ trên máy | CARDIO |  |
| Bicycling, Stationary / Đạp xe tại chỗ | CARDIO |  |
| Elliptical Trainer / Máy tập elliptical | CARDIO |  |
| Rowing, Stationary / Chèo thuyền tại chỗ | CARDIO |  |
| Rope Jumping / Nhảy dây | CARDIO |  |
| Stairmaster / Máy leo cầu thang | CARDIO |  |
| Recumbent Bike / Xe đạp nằm | CARDIO |  |
| Trail Running/Walking / Chạy/đi bộ đường mòn | CARDIO |  |
| Prowler Sprint / Chạy nước rút đẩy xe tạ | CARDIO |  |
| Step Mill / Máy leo bậc thang | CARDIO |  |
| Hamstring Stretch / Giãn cơ đùi sau | STRETCHING |  |
| Quad Stretch / Giãn cơ đùi trước | STRETCHING |  |
| Calf Stretch Hands Against Wall / Giãn bắp chân dựa tường | STRETCHING |  |
| Standing Lateral Stretch / Giãn cơ liên sườn đứng | STRETCHING |  |
| Child's Pose / Tư thế em bé | STRETCHING |  |
| Cat Stretch / Giãn lưng tư thế mèo | STRETCHING |  |
| Shoulder Stretch / Giãn vai qua ngực | STRETCHING |  |
| Triceps Stretch / Giãn cơ tay sau | STRETCHING |  |
| Chest And Front Of Shoulder Stretch / Giãn ngực và vai trước | STRETCHING |  |
| Groin and Back Stretch / Giãn háng và lưng | STRETCHING |  |
| World's Greatest Stretch / Chuỗi giãn cơ toàn thân | STRETCHING |  |
| Upper Back Stretch / Giãn lưng trên | STRETCHING |  |
| Seated Calf Stretch / Giãn bắp chân ngồi | STRETCHING |  |
| Triceps Overhead Extension with Rope / Kéo cáp tay sau qua đầu | TRICEPS | wger video exists |
| Close-Grip Dumbbell Press / Đẩy ngực tạ đơn tay hẹp | TRICEPS |  |
| Standing Military Press / Đẩy vai đứng tạ đòn | DELTOIDS | wger video exists |
| Arnold Dumbbell Press / Đẩy vai tạ đơn kiểu Arnold | DELTOIDS |  |
| Face Pull / Kéo cáp về mặt | DELTOIDS | wger video exists |
| Cable Shoulder Press / Đẩy vai cáp | DELTOIDS |  |
| Push Press / Đẩy vai bật gối (Push Press) | DELTOIDS |  |
| Sit-Up / Gập bụng toàn thân (Sit-up) | ABS |  |
| Plank / Plank chống khuỷu tay | ABS |  |
| Russian Twist / Xoay người Nga (Russian Twist) | ABS |  |
| Hanging Leg Raise / Nâng chân treo xà | ABS |  |
| Ab Crunch Machine / Gập bụng trên máy | ABS |  |
| Dead Bug / Dead Bug | ABS |  |
| Push-Up Wide / Hít đất tay rộng | CHEST |  |
| Incline Push-Up / Hít đất nâng cao tay | CHEST |  |
| One-Arm Dumbbell Row / Row tạ đơn một tay | BACK | wger video exists |
| One Arm Lat Pulldown / Kéo xô cáp một tay | BACK |  |
| Bent Over One-Arm Long Bar Row / Row tạ đòn một tay cúi người | BACK | wger video exists |
| Sumo Deadlift / Deadlift kiểu Sumo | LEGS | wger video exists |
| Glute Ham Raise / Nâng người Glute-Ham (GHR) | LEGS |  |

## Video candidates (wger.de, CC BY-SA 4.0) for a later wave

Not shipped. Every wger video is CC BY-SA 4.0. Uploader-provided, so the same provenance check as for images is needed before use.

| App exercise | wger exercise | Video | Author | Duration (s) | Size (MB) |
|---|---|---|---|---|---|
| Barbell Bench Press | 73 Bench Press | [23](https://wger.de/media/exercise-video/73/cfb72002-898f-443a-a124-a0bce8a2e6ad.MP4) | Goulart | 21.04 | 7.2 |
| Barbell Bench Press | 73 Bench Press | [81](https://wger.de/media/exercise-video/73/47859f3d-7cba-4faf-8ce5-62508fa97e20.MP4) | Goulart | 24.38 | 8.1 |
| Barbell Bench Press | 73 Bench Press | [82](https://wger.de/media/exercise-video/73/b773db70-143e-4957-bafd-16f9f06b0924.MP4) | Goulart | 25.66 | 1.8 |
| Barbell Bench Press | 73 Bench Press | [83](https://wger.de/media/exercise-video/73/636fc5a2-b156-4de7-9c1a-6f9ff8a74ccb.MP4) | Goulart | 8.94 | 0.6 |
| Barbell Bench Press | 73 Bench Press | [198](https://wger.de/media/exercise-video/73/332ccc3a-dd4d-4f75-b8b3-ef9dac393f66.mp4) | Goulart | 15.85 | 0.8 |
| Barbell Bench Press | 73 Bench Press | [199](https://wger.de/media/exercise-video/73/cecd0535-c81e-4b13-a3bf-a54aeb6e784f.mp4) | Goulart | 20.70 | 1.1 |
| Dumbbell Shoulder Press | 567 Shoulder Press, Dumbbells | [111](https://wger.de/media/exercise-video/567/ba7c85db-40f6-4dde-87f2-c44bc4ff2616.mp4) | Goulart | 11.02 | 9.0 |
| Dumbbell Shoulder Press | 567 Shoulder Press, Dumbbells | [112](https://wger.de/media/exercise-video/567/73530bff-ee9d-4334-b62a-c91ba8357f0e.mp4) | Goulart | 7.63 | 6.0 |
| Dumbbell Shoulder Press | 567 Shoulder Press, Dumbbells | [113](https://wger.de/media/exercise-video/567/2f18950d-186f-463d-9dcf-9b9d09fb9ec2.mp4) | Goulart | 12.37 | 9.4 |
| Dumbbell Shoulder Press | 567 Shoulder Press, Dumbbells | [114](https://wger.de/media/exercise-video/567/f8d771f9-492f-4743-a45d-747a3ef735ae.mp4) | Goulart | 6.47 | 4.1 |
| Dumbbell Shoulder Press | 567 Shoulder Press, Dumbbells | [189](https://wger.de/media/exercise-video/567/ef747529-03d3-4cf1-8054-681b6913df44.mp4) | Goulart | 23.13 | 16.6 |
| Lateral Raise | 348 Lateral Raises | [184](https://wger.de/media/exercise-video/348/db747ec0-6f38-4735-a0e4-5e5048a7536c.mp4) | Goulart | 18.25 | 14.3 |
| Barbell Squat | 615 Squats | [145](https://wger.de/media/exercise-video/615/341081aa-218d-4011-8e71-fe3ffde3a20e.mp4) | Goulart | 22.01 | 15.9 |
| Barbell Squat | 615 Squats | [146](https://wger.de/media/exercise-video/615/4a49b327-60a9-4e14-838f-42146a0f8c47.mp4) | Goulart | 14.11 | 12.2 |
| Barbell Squat | 615 Squats | [147](https://wger.de/media/exercise-video/615/85da86e9-0b89-49dc-b0ba-d7e19c9b6544.mp4) | Goulart | 36.27 | 30.9 |
| Barbell Squat | 615 Squats | [177](https://wger.de/media/exercise-video/615/dbc67ee7-f6a1-4805-acc4-3303365fa72d.mp4) | Goulart | 33.23 | 30.5 |
| Barbell Deadlift | 184 Deadlifts | [169](https://wger.de/media/exercise-video/184/264851ae-0fa3-4ff8-9f55-4208c7fe1f2d.mp4) | Goulart | 19.80 | 12.8 |
| Wide-Grip Lat Pulldown | 355 Lat Pull Down (Straight Back) | [104](https://wger.de/media/exercise-video/355/f4e760e3-bc34-4aa1-a1b4-650a07338377.mp4) | Goulart | 19.15 | 15.7 |
| Bent Over Barbell Row | 83 Bent Over Rowing | [93](https://wger.de/media/exercise-video/83/3719fa1a-33f3-44f8-a521-44f26731f7cf.mp4) | Goulart | 15.17 | 11.7 |
| Bent Over Barbell Row | 83 Bent Over Rowing | [94](https://wger.de/media/exercise-video/83/12124ca7-a180-47df-b7a8-98a5f0b6dd3d.mp4) | Goulart | 11.22 | 7.4 |
| Bent Over Barbell Row | 83 Bent Over Rowing | [95](https://wger.de/media/exercise-video/83/087194df-3359-4137-a902-9f8d20a79d1f.mp4) | Goulart | 5.73 | 5.1 |
| Barbell Curl | 91 Biceps Curls With Barbell | [130](https://wger.de/media/exercise-video/91/1dc0dbef-ae06-4938-991a-65c24cde5c38.mp4) | Goulart | 17.88 | 11.9 |
| Barbell Curl | 91 Biceps Curls With Barbell | [131](https://wger.de/media/exercise-video/91/116bd377-03f1-4cbb-b766-0e7b71fedc77.mp4) | Goulart | 11.24 | 7.7 |
| Barbell Curl | 91 Biceps Curls With Barbell | [225](https://wger.de/media/exercise-video/91/0a3abb12-a716-490b-94b9-990cd7fc62a0.mp4) | Goulart | 12.35 | 8.3 |
| Triceps Pushdown | 660 Triceps Extensions on Cable With Bar | [135](https://wger.de/media/exercise-video/660/8dd24e01-ea03-4140-9ffd-361f74ebe38f.MP4) | Goulart | 19.20 | 5.7 |
| Triceps Pushdown | 660 Triceps Extensions on Cable With Bar | [175](https://wger.de/media/exercise-video/660/be6eded8-0bbb-4590-8240-07fc3f1fee36.MP4) | Goulart | 17.14 | 5.5 |
| Leg Press | 371 Leg Press | [220](https://wger.de/media/exercise-video/371/bbc36231-27d3-4038-97eb-29c8c28b4c42.mp4) | Goulart | 34.70 | 22.8 |
| Leg Press | 371 Leg Press | [221](https://wger.de/media/exercise-video/371/01bbfa4a-634b-483c-a111-9e5cd904832a.mp4) | Goulart | 26.37 | 22.7 |
| Leg Press | 371 Leg Press | [222](https://wger.de/media/exercise-video/371/ead7ed04-41e9-46f2-86c4-72694229ba72.mp4) | Goulart | 17.63 | 8.2 |
| Dumbbell Lunges | 205 Dumbbell Lunges Standing | [207](https://wger.de/media/exercise-video/205/8b5acf7e-0e22-46d8-b5a9-6f7b4b94cfc5.mp4) | Goulart | 17.08 | 12.7 |
| Dumbbell Lunges | 205 Dumbbell Lunges Standing | [208](https://wger.de/media/exercise-video/205/93b5f6bd-bddc-4a47-9a7c-f1be45c52b1c.mp4) | Goulart | 17.93 | 12.4 |
| Barbell Hip Thrust | 294 Hip Thrust | [245](https://wger.de/media/exercise-video/294/77b99a16-da82-4236-8f1c-54d51e8b9d57.mp4) | Goulart | 30.20 | 17.4 |
| Barbell Hip Thrust | 294 Hip Thrust | [246](https://wger.de/media/exercise-video/294/c6cf78b8-25b8-4afe-854b-6d29af10fcc9.mp4) | Goulart | 26.13 | 15.9 |
| Dumbbell Bicep Curl | 1192 Alternating Biceps Curls With Dumbbell | [172](https://wger.de/media/exercise-video/1192/83e33344-7543-4e0f-81b4-43990d38e7f3.mp4) | Goulart | 12.65 | 7.7 |
| Dumbbell Bicep Curl | 92 Biceps Curls With Dumbbell | [224](https://wger.de/media/exercise-video/92/4b2bd6aa-6104-48c1-a7db-4a333dc2aff0.mp4) | Goulart | 10.93 | 5.9 |
| Hammer Curls | 272 Hammer Curls | [227](https://wger.de/media/exercise-video/272/90caa959-13da-4620-94cb-d99212158bb8.mp4) | Goulart | 10.37 | 5.6 |
| Preacher Curl | 465 Preacher Curls | [132](https://wger.de/media/exercise-video/465/be212721-5167-4a2f-9a16-70d8a8c5aec7.mp4) | Goulart | 16.22 | 10.9 |
| Preacher Curl | 465 Preacher Curls | [229](https://wger.de/media/exercise-video/465/e514eea3-7d8a-4e97-a3c1-0557854cfe1c.mp4) | Goulart | 25.78 | 19.7 |
| Preacher Curl | 465 Preacher Curls | [230](https://wger.de/media/exercise-video/465/994a909a-8780-4685-a131-d40075b010bf.mp4) | Goulart | 14.32 | 11.1 |
| Cable Hammer Curls - Rope Attachment | 275 Hammercurls on Cable | [134](https://wger.de/media/exercise-video/275/aa8b1e86-f7ab-45c1-8bc7-19275b47cacb.mp4) | Goulart | 7.63 | 5.6 |
| Cable Hammer Curls - Rope Attachment | 275 Hammercurls on Cable | [223](https://wger.de/media/exercise-video/275/380b6f5a-73ca-4a8f-afaa-1cca5740599c.mp4) | Goulart | 11.85 | 10.0 |
| Standing Biceps Cable Curl | 95 Biceps Curl With Cable | [133](https://wger.de/media/exercise-video/95/8294680f-3e56-4947-af14-9d66645dd8e2.MP4) | Goulart | 10.75 | 3.4 |
| Standing Biceps Cable Curl | 95 Biceps Curl With Cable | [174](https://wger.de/media/exercise-video/95/22181867-591a-4e3a-a548-f6ac18c1df8e.mp4) | Goulart | 8.90 | 6.1 |
| Standing Biceps Cable Curl | 95 Biceps Curl With Cable | [226](https://wger.de/media/exercise-video/95/0cee0adc-4317-4e86-8c98-260bdcac4a79.mp4) | Goulart | 10.45 | 7.4 |
| Triceps Pushdown - Rope Attachment | 1900 Tricep Rope Pushdowns | [136](https://wger.de/media/exercise-video/1900/f7a3e1ae-0cc7-4988-a82e-58e7a5a8e215.MP4) | Goulart | 8.68 | 3.4 |
| Triceps Pushdown - Rope Attachment | 1900 Tricep Rope Pushdowns | [137](https://wger.de/media/exercise-video/1900/007caf9d-6be0-4e9e-8b72-577a666d23e5.MP4) | Goulart | 7.06 | 2.7 |
| EZ-Bar Skullcrusher | 246 Skullcrusher SZ-bar | [61](https://wger.de/media/exercise-video/246/75eb8c88-922e-45c5-8be3-ac073f62b63f.MP4) | Goulart | 15.23 | 4.1 |
| EZ-Bar Skullcrusher | 246 Skullcrusher SZ-bar | [142](https://wger.de/media/exercise-video/246/b3f1101f-c5b3-4a36-9f0b-7c1b9448035b.MP4) | Goulart | 37.52 | 14.0 |
| EZ-Bar Skullcrusher | 246 Skullcrusher SZ-bar | [237](https://wger.de/media/exercise-video/246/55465ec1-d5cd-4b69-9115-1594037c828c.mp4) | Goulart | 18.08 | 7.0 |
| EZ-Bar Skullcrusher | 246 Skullcrusher SZ-bar | [238](https://wger.de/media/exercise-video/246/0f5dd0d2-6c1e-4482-bdd5-6d4532e2e64d.mp4) | Goulart | 10.87 | 3.0 |
| Triceps Overhead Extension with Rope | 1513 Overhead Cable Tricep Extension | [139](https://wger.de/media/exercise-video/1513/fd300c18-73e5-4441-a863-833e5bde49a2.MP4) | Goulart | 10.66 | 5.0 |
| Dips - Triceps Version | 194 Dips | [64](https://wger.de/media/exercise-video/194/d039ec90-474d-47a9-a3ad-bf0b00828c82.MP4) | Goulart | 12.75 | 5.4 |
| Dips - Triceps Version | 194 Dips | [239](https://wger.de/media/exercise-video/194/5a211a6c-18e4-4a71-ba99-a957f5eb53b0.mp4) | Goulart | 16.32 | 8.1 |
| Dips - Triceps Version | 194 Dips | [240](https://wger.de/media/exercise-video/194/7bd969ea-a602-420b-ab92-607388f2f91b.mp4) | Goulart | 10.12 | 4.3 |
| Standing Dumbbell Triceps Extension | 211 Dumbbell Triceps Extension | [140](https://wger.de/media/exercise-video/211/12fa59a1-5578-4b5c-bb23-f71bc98afa09.MP4) | Goulart | 17.00 | 7.4 |
| Standing Dumbbell Triceps Extension | 211 Dumbbell Triceps Extension | [233](https://wger.de/media/exercise-video/211/51160514-031e-45ef-a526-385b7d76dfbd.mp4) | Goulart | 31.97 | 11.3 |
| Tricep Dumbbell Kickback | 655 Tricep Dumbbell Kickback | [97](https://wger.de/media/exercise-video/655/e5cf126f-aec4-46af-9dc7-045a60c22def.mp4) | Goulart | 20.40 | 12.6 |
| Tricep Dumbbell Kickback | 655 Tricep Dumbbell Kickback | [248](https://wger.de/media/exercise-video/655/da2fafdb-4925-4d70-87f4-55b9161e7423.mp4) | Goulart | 12.13 | 4.3 |
| Tricep Dumbbell Kickback | 655 Tricep Dumbbell Kickback | [249](https://wger.de/media/exercise-video/655/ccc244f4-5963-40f0-9135-b215c3b173cb.mp4) | Goulart | 10.20 | 3.2 |
| Tricep Dumbbell Kickback | 655 Tricep Dumbbell Kickback | [250](https://wger.de/media/exercise-video/655/349223a2-995e-48f4-bb96-d530c0f24022.mp4) | Goulart | 13.10 | 4.0 |
| Lying Dumbbell Tricep Extension | 245 Skullcrusher Dumbbells | [141](https://wger.de/media/exercise-video/245/dc3e5939-7f95-44a1-8329-a62941d04a84.MP4) | Goulart | 12.79 | 4.0 |
| Lying Dumbbell Tricep Extension | 245 Skullcrusher Dumbbells | [236](https://wger.de/media/exercise-video/245/aa9632d2-91b1-4d6a-a07e-926a312a93c6.mp4) | Goulart | 18.67 | 5.5 |
| Barbell Shoulder Press | 566 Shoulder Press, Barbell | [120](https://wger.de/media/exercise-video/566/7e0d9484-1226-486c-9c57-990fac0e258a.mp4) | Goulart | 10.93 | 6.7 |
| Standing Military Press | 687 Overhead Press | [117](https://wger.de/media/exercise-video/687/5f488060-d579-42f3-b9db-a74f533a92e4.mp4) | Goulart | 8.43 | 7.2 |
| Standing Military Press | 687 Overhead Press | [118](https://wger.de/media/exercise-video/687/736a5e12-013b-4fdc-a053-c855757f706d.mp4) | Goulart | 7.55 | 6.3 |
| Standing Military Press | 687 Overhead Press | [119](https://wger.de/media/exercise-video/687/77ecfab0-3141-4ffb-bfa2-fbb61b9c78a9.mp4) | Goulart | 11.08 | 9.7 |
| Seated Barbell Military Press | 566 Shoulder Press, Barbell | [120](https://wger.de/media/exercise-video/566/7e0d9484-1226-486c-9c57-990fac0e258a.mp4) | Goulart | 10.93 | 6.7 |
| Front Dumbbell Raise | 256 Front Raises | [80](https://wger.de/media/exercise-video/256/c45375e3-e0a6-4d1b-ac0d-0364c97e399f.mp4) | Goulart | 8.37 | 6.0 |
| Front Dumbbell Raise | 256 Front Raises | [121](https://wger.de/media/exercise-video/256/3883f9b7-fa88-40b5-8d55-8e30b4c7da73.mp4) | Goulart | 10.80 | 7.6 |
| Front Dumbbell Raise | 256 Front Raises | [170](https://wger.de/media/exercise-video/256/d89c8ebc-60dc-49ac-a10d-fdfb6e14ee9f.mp4) | Goulart | 10.48 | 7.3 |
| Reverse Flyes | 82 Bent-over Lateral Raises | [178](https://wger.de/media/exercise-video/82/47041d26-85e6-427c-93c0-2c8991aa32c1.mp4) | Goulart | 7.60 | 4.8 |
| Reverse Flyes | 82 Bent-over Lateral Raises | [185](https://wger.de/media/exercise-video/82/8a184f93-3097-4bb7-8abf-6902a9e609ae.mp4) | Goulart | 6.97 | 4.5 |
| Reverse Flyes | 82 Bent-over Lateral Raises | [186](https://wger.de/media/exercise-video/82/9f73d70f-3a98-4217-8721-1497b033e224.mp4) | Goulart | 6.37 | 4.0 |
| Reverse Flyes | 82 Bent-over Lateral Raises | [187](https://wger.de/media/exercise-video/82/4ed0996f-7dcc-49b6-bb17-71a39e29e3bc.mp4) | Goulart | 9.80 | 7.7 |
| Face Pull | 222 Facepull | [251](https://wger.de/media/exercise-video/222/8cce1853-e034-4953-8c41-0ba52b4442e7.mp4) | Goulart | 8.70 | 5.1 |
| Face Pull | 222 Facepull | [252](https://wger.de/media/exercise-video/222/4b173df5-6e30-4175-b3f7-5c70d254d9af.mp4) | Goulart | 8.57 | 5.7 |
| Upright Barbell Row | 693 Upright Row, SZ-bar | [127](https://wger.de/media/exercise-video/693/61140d65-3014-49b6-9d18-f98f71153e03.mp4) | Goulart | 13.30 | 8.5 |
| Upright Barbell Row | 693 Upright Row, SZ-bar | [128](https://wger.de/media/exercise-video/693/135c4611-8779-416e-9162-9f436b9dd094.mp4) | Goulart | 9.30 | 5.9 |
| Front Cable Raise | 1731 Front Raise (Cable) | [122](https://wger.de/media/exercise-video/1731/9b6c6282-b62a-43aa-98a4-98f236e3a7ee.mp4) | Goulart | 12.78 | 8.4 |
| Barbell Incline Bench Press - Medium Grip | 538 Incline Bench Press - Barbell | [193](https://wger.de/media/exercise-video/538/1add5513-4c51-49d1-affe-e8ccfc6a4526.mp4) | Goulart | 19.86 | 5.9 |
| Dumbbell Bench Press | 75 Benchpress Dumbbells | [84](https://wger.de/media/exercise-video/75/80b9ff28-2c65-4c3d-8dfd-ed573ed60d2c.MP4) | Goulart | 15.51 | 5.4 |
| Dumbbell Bench Press | 75 Benchpress Dumbbells | [194](https://wger.de/media/exercise-video/75/9b11376f-ba10-4e74-b43d-fd22a077e960.mp4) | Goulart | 14.10 | 4.3 |
| Dumbbell Bench Press | 75 Benchpress Dumbbells | [195](https://wger.de/media/exercise-video/75/289fad28-6abb-4d88-a398-78fd329ba289.mp4) | Goulart | 30.03 | 9.4 |
| Dumbbell Bench Press | 75 Benchpress Dumbbells | [196](https://wger.de/media/exercise-video/75/2cfbe1d5-69d0-402f-98c7-73206fe4b234.mp4) | Goulart | 28.20 | 9.5 |
| Dumbbell Bench Press | 75 Benchpress Dumbbells | [197](https://wger.de/media/exercise-video/75/e0877b54-4a5a-483f-8783-173a836b6fba.mp4) | Goulart | 11.23 | 4.4 |
| Incline Dumbbell Press | 537 Incline Bench Press - Dumbbell | [200](https://wger.de/media/exercise-video/537/e8987644-a057-43e4-a404-b9794dfe23ad.mp4) | Goulart | 27.44 | 10.2 |
| Dumbbell Flyes | 238 Fly With Dumbbells | [85](https://wger.de/media/exercise-video/238/8b5935a2-0cfb-4579-9e8f-40b6218d1d25.MP4) | Goulart | 45.93 | 16.9 |
| Machine Bench Press | 379 Leverage Machine Chest Press | [253](https://wger.de/media/exercise-video/379/8de493cd-9bed-4791-8260-1a11485452a0.mp4) | gustavo5 | 0.00 | 0.0 |
| Machine Bench Press | 379 Leverage Machine Chest Press | [254](https://wger.de/media/exercise-video/379/2be931df-6a0f-4df8-bb6a-da245aaa8dca.mp4) | gustavo5 | 0.00 | 0.0 |
| Dips - Chest Version | 194 Dips | [64](https://wger.de/media/exercise-video/194/d039ec90-474d-47a9-a3ad-bf0b00828c82.MP4) | Goulart | 12.75 | 5.4 |
| Dips - Chest Version | 194 Dips | [239](https://wger.de/media/exercise-video/194/5a211a6c-18e4-4a71-ba99-a957f5eb53b0.mp4) | Goulart | 16.32 | 8.1 |
| Dips - Chest Version | 194 Dips | [240](https://wger.de/media/exercise-video/194/7bd969ea-a602-420b-ab92-607388f2f91b.mp4) | Goulart | 10.12 | 4.3 |
| Pullups | 475 Pull-ups | [244](https://wger.de/media/exercise-video/475/11ab2a25-ca6b-481f-9161-1043c17e2534.mp4) | Goulart | 18.77 | 14.2 |
| One-Arm Dumbbell Row | 81 Bent Over Dumbbell Rows (Single Arm) | [96](https://wger.de/media/exercise-video/81/e77555c7-8165-44c9-904d-2007471d8232.mp4) | Goulart | 22.57 | 16.9 |
| Seated Cable Rows | 1117 Seated Cable Row | [105](https://wger.de/media/exercise-video/1117/164a6d0d-dacf-44f3-81f1-8e74a35b0300.mp4) | Goulart | 12.13 | 11.7 |
| Seated Cable Rows | 1117 Seated Cable Row | [106](https://wger.de/media/exercise-video/1117/b81d062c-e1ce-461d-8c1e-c7761e97a14d.mp4) | Goulart | 25.80 | 19.6 |
| Seated Cable Rows | 512 Rowing seated, narrow grip | [179](https://wger.de/media/exercise-video/512/ab5212dc-7bd7-499e-9cc1-c6449948fe1b.mp4) | Goulart | 10.48 | 7.3 |
| Dumbbell Shrug | 572 Shrugs, Dumbbells | [129](https://wger.de/media/exercise-video/572/06aa0297-4619-45d5-bc25-90cce4979d1a.mp4) | Goulart | 9.34 | 5.7 |
| Bent Over One-Arm Long Bar Row | 1304 Meadows Row | [91](https://wger.de/media/exercise-video/1304/ce88956b-bc16-499d-a71d-7cf4d7147906.mp4) | Goulart | 14.55 | 11.1 |
| Bent Over One-Arm Long Bar Row | 1304 Meadows Row | [92](https://wger.de/media/exercise-video/1304/ea87c7bf-0ef3-498f-947a-a44ba41768b4.mp4) | Goulart | 14.73 | 11.8 |
| Front Squat (Clean Grip) | 257 Front Squats | [201](https://wger.de/media/exercise-video/257/01b07979-f498-45ec-b074-4b9bcac49f2d.mp4) | Goulart | 19.35 | 14.6 |
| Front Squat (Clean Grip) | 257 Front Squats | [202](https://wger.de/media/exercise-video/257/82c06ee5-f231-49fc-9eee-77bbb68d8e58.mp4) | Goulart | 17.05 | 20.8 |
| Front Squat (Clean Grip) | 257 Front Squats | [203](https://wger.de/media/exercise-video/257/2a94a916-5508-41d7-8a6f-d98baf3f085e.mp4) | Goulart | 8.25 | 6.1 |
| Front Squat (Clean Grip) | 257 Front Squats | [204](https://wger.de/media/exercise-video/257/54f5350c-967a-4c2c-ac61-6f36ad48493a.mp4) | Goulart | 16.10 | 13.1 |
| Barbell Lunge | 46 Barbell Lunges Standing | [205](https://wger.de/media/exercise-video/46/c029b425-3331-480e-9c40-a68a7fc39c15.mp4) | Goulart | 12.98 | 7.6 |
| Barbell Lunge | 46 Barbell Lunges Standing | [206](https://wger.de/media/exercise-video/46/2c48bf6f-e1ba-406c-9a5e-48707abcf4c5.mp4) | Goulart | 8.08 | 5.4 |
| Lying Leg Curls | 365 Leg Curls (laying) | [211](https://wger.de/media/exercise-video/365/61c8c988-2a61-4254-b992-52f68b822eff.mp4) | Goulart | 15.07 | 9.7 |
| Lying Leg Curls | 365 Leg Curls (laying) | [212](https://wger.de/media/exercise-video/365/38db5fc0-9bbc-4747-bb97-aed6d9d9e999.mp4) | Goulart | 23.54 | 16.6 |
| Seated Leg Curl | 366 Leg Curls (sitting) | [213](https://wger.de/media/exercise-video/366/b230ec0b-1c08-4578-9d27-7e7fd5ff6392.mp4) | Goulart | 24.90 | 15.9 |
| Romanian Deadlift | 507 Romanian Deadlift | [180](https://wger.de/media/exercise-video/507/b683ff23-5eb7-4631-bd82-12ca7cd61165.mp4) | Goulart | 13.00 | 8.1 |
| Romanian Deadlift | 507 Romanian Deadlift | [181](https://wger.de/media/exercise-video/507/7dbdf3ed-cd14-4a1a-8906-3f8bde7b87f1.mp4) | Goulart | 17.68 | 11.9 |
| Romanian Deadlift | 507 Romanian Deadlift | [182](https://wger.de/media/exercise-video/507/d665fe2c-ffc7-4479-af26-39a579593fa2.mp4) | Goulart | 29.50 | 20.6 |
| Sumo Deadlift | 630 Sumo Deadlift | [110](https://wger.de/media/exercise-video/630/f5e3c55a-d660-446d-90ae-692b07cfaec0.mp4) | Goulart | 27.55 | 21.1 |
| Standing Calf Raises | 622 Standing Calf Raises | [191](https://wger.de/media/exercise-video/622/53776e4d-a2f3-4042-b3c1-b0f2be2d99af.mp4) | Goulart | 16.80 | 6.8 |
| Standing Calf Raises | 622 Standing Calf Raises | [192](https://wger.de/media/exercise-video/622/1eb8afcb-4c81-49d1-87be-bccec261473e.mp4) | Goulart | 16.43 | 8.0 |
| Seated Calf Raise | 590 Sitting Calf Raises | [190](https://wger.de/media/exercise-video/590/aced4d22-1d08-49a0-90e8-09b2c07b7f00.mp4) | Goulart | 20.72 | 11.1 |
| Thigh Abductor | 1748 Machine Hip Abduction | [158](https://wger.de/media/exercise-video/1748/a98aa4e6-59be-44f0-83a6-f389e7395d8a.mp4) | Goulart | 26.19 | 16.3 |
| Thigh Abductor | 1748 Machine Hip Abduction | [159](https://wger.de/media/exercise-video/1748/56056cd6-fa65-4e96-83c3-25410d71cd47.mp4) | Goulart | 27.48 | 18.6 |
| Thigh Adductor | 12 Seated Hip Adduction | [247](https://wger.de/media/exercise-video/12/a79a9c84-d84f-4152-a8f1-8c524343f0c3.mp4) | Goulart | 20.87 | 14.6 |

## P1-7 library expansion (2026-12-26)

117 exercises were added (`SeedExercisesExpansion.kt`, `SeedExercisesExpansionLower.kt`). Only Everkinetic drawings from github.com/everkinetic/data (CC BY-SA 4.0, Greg Priday) were used, applied with `tools/exercise-media/add_everkinetic.py` (mapping in `mapping.E_EXPANSION`), same crop/scale/WebP treatment and provenance policy as above. Three candidate ids (0003 machine shoulder press, 0084 incline chest press machine, 0283 standing dumbbell calf raise) have no PNG in the repository, so those exercises use the placeholder.

- App exercises: 272 (155 + 117)
- New exercises with licensed images: **55** (exact 47, close variant 8); 2 of them reuse files already shipped (ek_0130, ek_0137)
- New exercises without image (placeholder): 62
- All exercises with images: 86 + 55 = 141

| App exercise (EN / VI) | Everkinetic id | Match |
|---|---|---|
| Smith Machine Bench Press / Đẩy ngực máy Smith | [0078](https://github.com/everkinetic/data/tree/main/src/exercises/0078) | exact |
| Smith Machine Incline Bench Press / Đẩy ngực dốc lên máy Smith | [0081](https://github.com/everkinetic/data/tree/main/src/exercises/0081) | exact |
| Dumbbell Pullover / Kéo tạ đơn qua đầu (Pullover) | [0079](https://github.com/everkinetic/data/tree/main/src/exercises/0079) | exact |
| Incline Cable Fly / Bay ngực cáp ghế nghiêng | [0060](https://github.com/everkinetic/data/tree/main/src/exercises/0060) | exact |
| Decline (Feet-Elevated) Push-Up / Hít đất gác chân cao | [0075](https://github.com/everkinetic/data/tree/main/src/exercises/0075) | exact |
| Resistance Band Chest Fly / Ép ngực dây kháng lực | [0050](https://github.com/everkinetic/data/tree/main/src/exercises/0050) | exact |
| Straight-Arm Pulldown / Kéo cáp tay thẳng | [0092](https://github.com/everkinetic/data/tree/main/src/exercises/0092) | exact |
| Underhand Lat Pulldown / Kéo xô cáp ngửa tay | [0093](https://github.com/everkinetic/data/tree/main/src/exercises/0093) | exact |
| Reverse-Grip Barbell Row / Row tạ đòn ngửa tay | [0026](https://github.com/everkinetic/data/tree/main/src/exercises/0026) | exact |
| Dumbbell Deadlift / Deadlift tạ đơn | [0107](https://github.com/everkinetic/data/tree/main/src/exercises/0107) | exact |
| Barbell Good Morning / Good Morning tạ đòn | [0101](https://github.com/everkinetic/data/tree/main/src/exercises/0101) | exact |
| Superman / Siêu nhân (Superman) | [0105](https://github.com/everkinetic/data/tree/main/src/exercises/0105) | exact |
| Back Extension on Stability Ball / Ưỡn lưng trên bóng tập | [0104](https://github.com/everkinetic/data/tree/main/src/exercises/0104) | exact |
| Neutral-Grip Pull-Up / Kéo xà tay song song | [0090](https://github.com/everkinetic/data/tree/main/src/exercises/0090) | exact |
| Cable Shrug / Nhún vai cáp | [0009](https://github.com/everkinetic/data/tree/main/src/exercises/0009) | exact |
| Wide-Grip Seated Cable Row / Kéo cáp ngồi tay rộng | [0025](https://github.com/everkinetic/data/tree/main/src/exercises/0025) | variant |
| Machine Hack Squat / Hack squat trên máy | [0123](https://github.com/everkinetic/data/tree/main/src/exercises/0123) | exact |
| Smith Machine Squat / Squat máy Smith | [0124](https://github.com/everkinetic/data/tree/main/src/exercises/0124) | exact |
| Dumbbell Reverse Lunge / Lunge lùi tạ đơn | [0129](https://github.com/everkinetic/data/tree/main/src/exercises/0129) | exact |
| Dumbbell Walking Lunge / Lunge bước đi tạ đơn | [0121](https://github.com/everkinetic/data/tree/main/src/exercises/0121) | exact |
| Dumbbell Squat / Squat tạ đơn | [0130](https://github.com/everkinetic/data/tree/main/src/exercises/0130) | exact |
| Standing Leg Curl / Gập đùi sau đứng trên máy | [0120](https://github.com/everkinetic/data/tree/main/src/exercises/0120) | exact |
| Narrow-Stance Leg Press / Đạp đùi máy chân hẹp | [0143](https://github.com/everkinetic/data/tree/main/src/exercises/0143) | exact |
| Leg Press Calf Raise / Nhón gót trên máy đạp đùi | [0273](https://github.com/everkinetic/data/tree/main/src/exercises/0273) | exact |
| Dumbbell Step-Up / Bước lên bục tạ đơn | [0137](https://github.com/everkinetic/data/tree/main/src/exercises/0137) | exact |
| Dumbbell Sumo Squat / Squat sumo tạ đơn | [0152](https://github.com/everkinetic/data/tree/main/src/exercises/0152) | exact |
| Glute-Focused 45° Back Extension / Ưỡn hông ghế 45 độ (thiên mông) | [0103](https://github.com/everkinetic/data/tree/main/src/exercises/0103) | variant |
| Dumbbell Upright Row / Kéo tạ đơn thẳng đứng | [0016](https://github.com/everkinetic/data/tree/main/src/exercises/0016) | exact |
| Cable Upright Row / Kéo cáp thẳng đứng | [0015](https://github.com/everkinetic/data/tree/main/src/exercises/0015) | exact |
| Lying Rear Delt Raise / Nâng tạ vai sau nằm sấp | [0023](https://github.com/everkinetic/data/tree/main/src/exercises/0023) | exact |
| Band Pull-Apart / Kéo giãn dây kháng lực | [0020](https://github.com/everkinetic/data/tree/main/src/exercises/0020) | variant |
| Alternating Dumbbell Curl / Cuốn tạ đơn luân phiên | [0223](https://github.com/everkinetic/data/tree/main/src/exercises/0223) | exact |
| Cross-Body Hammer Curl / Cuốn búa chéo người | [0221](https://github.com/everkinetic/data/tree/main/src/exercises/0221) | exact |
| Spider Curl / Cuốn tay Spider | [0245](https://github.com/everkinetic/data/tree/main/src/exercises/0245) | exact |
| Cable Preacher Curl / Cuốn tay ghế Scott với cáp | [0217](https://github.com/everkinetic/data/tree/main/src/exercises/0217) | exact |
| High Cable Curl / Cuốn tay cáp cao | [0229](https://github.com/everkinetic/data/tree/main/src/exercises/0229) | exact |
| One-Arm Dumbbell Preacher Curl / Cuốn tạ đơn ghế Scott một tay | [0237](https://github.com/everkinetic/data/tree/main/src/exercises/0237) | exact |
| Resistance Band Curl / Cuốn tay dây kháng lực | [0261](https://github.com/everkinetic/data/tree/main/src/exercises/0261) | variant |
| Barbell Drag Curl / Cuốn tay kéo dọc thân (Drag Curl) | [0222](https://github.com/everkinetic/data/tree/main/src/exercises/0222) | exact |
| Diamond Push-Up / Hít đất kim cương | [0188](https://github.com/everkinetic/data/tree/main/src/exercises/0188) | variant |
| Seated Two-Arm Dumbbell Overhead Extension / Đẩy tạ đơn tay sau qua đầu ngồi | [0192](https://github.com/everkinetic/data/tree/main/src/exercises/0192) | exact |
| Single-Arm Cable Triceps Extension / Duỗi cáp tay sau một tay | [0166](https://github.com/everkinetic/data/tree/main/src/exercises/0166) | variant |
| Reverse-Grip Triceps Pushdown / Đẩy cáp tay sau ngửa tay | [0189](https://github.com/everkinetic/data/tree/main/src/exercises/0189) | exact |
| V-Bar Triceps Pushdown / Đẩy cáp tay sau thanh chữ V | [0207](https://github.com/everkinetic/data/tree/main/src/exercises/0207) | exact |
| JM Press / JM Press | [0175](https://github.com/everkinetic/data/tree/main/src/exercises/0175) | exact |
| Lying Leg Raise / Nâng chân nằm | [0021](https://github.com/everkinetic/data/tree/main/src/exercises/0021) | variant |
| Bent-Knee Hip Raise / Nâng hông gập gối | [0287](https://github.com/everkinetic/data/tree/main/src/exercises/0287) | exact |
| Cross-Body Crunch / Gập bụng chéo | [0289](https://github.com/everkinetic/data/tree/main/src/exercises/0289) | exact |
| Dumbbell Side Bend / Nghiêng người tạ đơn | [0294](https://github.com/everkinetic/data/tree/main/src/exercises/0294) | exact |
| Stability Ball Crunch / Gập bụng trên bóng tập | [0295](https://github.com/everkinetic/data/tree/main/src/exercises/0295) | exact |
| Stability Ball Knee Tuck / Kéo gối trên bóng tập | [0296](https://github.com/everkinetic/data/tree/main/src/exercises/0296) | exact |
| Flutter Kicks / Đá chân luân phiên (Flutter Kicks) | [0116](https://github.com/everkinetic/data/tree/main/src/exercises/0116) | variant |
| Ankle Circles / Xoay cổ chân | [0270](https://github.com/everkinetic/data/tree/main/src/exercises/0270) | exact |
| Knee Circles / Xoay gối | [0277](https://github.com/everkinetic/data/tree/main/src/exercises/0277) | exact |
| Reverse Plate Curl / Cuốn đĩa tạ úp tay | [0241](https://github.com/everkinetic/data/tree/main/src/exercises/0241) | exact |

New exercises without an image:

Incline Chest Press Machine, Low-to-High Cable Fly, Knee Push-Up, Dumbbell Floor Press, Seated Machine Row, Chest-Supported Dumbbell Row, Seated Resistance Band Row, Prone Y-T-W Raise, Machine Shoulder Press, Single-Arm Cable Lateral Raise, Reverse Pec Deck, Pike Push-Up, Cable External Rotation, Resistance Band Lateral Raise, Resistance Band Triceps Pushdown, Dead Hang, Dumbbell Bulgarian Split Squat, Bodyweight Squat, Jump Squat, Bodyweight Reverse Lunge, Dumbbell Romanian Deadlift, Wall Sit, Standing Dumbbell Calf Raise, Single-Leg Calf Raise, Lateral Lunge, Dumbbell Hip Thrust, Hip Thrust Machine, Standing Cable Hip Abduction, Banded Lateral Walk, Fire Hydrant, Clamshell, Frog Pump, Single-Leg Dumbbell Romanian Deadlift, Curtsy Lunge, Seated Band Hip Abduction, Mountain Climber, Hollow Body Hold, Bird Dog, Cable Pallof Press, Cable Woodchop, Captain's Chair Knee Raise, Plank Shoulder Tap, Burpee, Jumping Jack, High Knees, Incline Treadmill Walk, Battle Rope Waves, Shadow Boxing, Fan Air Bike, Kneeling Hip Flexor Stretch, Pigeon Pose, Lying Figure-4 Glute Stretch, Butterfly Stretch, Cobra Stretch, Open Book Thoracic Rotation, Doorway Chest Stretch, Deep Squat Hold, Stick Shoulder Dislocates, Neck Side Stretch, Kettlebell Swing, Dumbbell Thruster, Medicine Ball Slam
