# LifePin

แผนทั้งหมดอยู่ใน [LifePin_Build_Plan.md](LifePin_Build_Plan.md) — อ่านก่อนทำงานทุกครั้ง

## กฎ
- ทำทีละเฟส จบเฟสต้องรันได้และผ่าน "เกณฑ์ผ่าน" ของเฟสนั้นก่อนเริ่มเฟสถัดไป
- ห้ามข้ามเกณฑ์ผ่าน ห้ามเพิ่มฟีเจอร์นอกขอบเขต MVP
- การตัดสินใจใน section 0 ห้ามเปลี่ยนโดยไม่ถามเจ้าของ
- เจอเรื่องใน section 5 (ประเภทที่พูด, sideload, backup, ดีไซน์) ให้ถามก่อน
- ข้อความ UI ทั้งหมดต้องอยู่ใน `strings.xml` (`values`, `values-th`) ห้าม hardcode
- Git เก็บเฉพาะโค้ด ไม่เก็บข้อมูลผู้ใช้ และห้าม commit signing key

## โครงสร้าง
single module `app`, package `app.lifepin`, แพ็กเกจย่อย `data / domain / voice / ui / widget / notify / settings`
