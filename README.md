# CSV Data Viewer — IntelliJ Plugin

Plugin cho phép xem và chỉnh sửa file CSV dưới dạng bảng (data view) trên các IDE JetBrains bản Community: IntelliJ IDEA CE, PyCharm CE, GoLand.

## Tính năng

- Tab "Data" ở dưới text editor khi mở file `.csv`
- Hiển thị CSV dưới dạng bảng, row đầu tiên làm header
- Click header column để sort (asc/desc)
- Global search + filter theo column cụ thể
- Excel-style filter: click icon ▼ trên header column → chọn giá trị cần hiển thị
- Edit cell trực tiếp, auto-save khi thay đổi
- Nút + thêm dòng, nút − xóa dòng đang chọn
- Encoding: UTF-8
- Delimiter: comma (,)

## Yêu cầu

- JDK 17+
- IDE target: IntelliJ Platform 2024.1+

## Build

```bash
./gradlew build
```

File plugin sẽ được tạo tại:
```
build/distributions/csv-data-viewer-1.0.0.zip
```

## Cài đặt plugin

1. Mở IDE (IntelliJ IDEA / PyCharm / GoLand)
2. `Settings → Plugins → ⚙️ → Install Plugin from Disk...`
3. Chọn file `csv-data-viewer-1.0.0.zip`
4. Restart IDE
5. Mở bất kỳ file `.csv` → thấy tab "Data" ở dưới editor

## Update plugin

Làm lại bước cài đặt với file zip mới. IDE tự detect và overwrite plugin cũ.

## Phát triển

Mở project bằng IntelliJ IDEA (bản Ultimate hoặc Community đều được).

Chạy plugin trong sandbox IDE để test:
```bash
./gradlew runIde
```

Lệnh này sẽ mở một instance IDE mới với plugin đã được cài sẵn để test.

## Cấu trúc project

```
src/main/kotlin/com/csvviewer/
├── CsvFileEditorProvider.kt   # Đăng ký tab "Data" cho file .csv
├── CsvDataEditor.kt           # UI chính: toolbar + table + status bar
├── CsvTableModel.kt           # Parse CSV → TableModel
├── CsvFilterHeader.kt         # Excel-style column filter trên header
└── CsvWriter.kt               # Serialize table → CSV string
```

## License

Open source — internal use.
