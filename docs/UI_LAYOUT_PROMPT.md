# Prompt kiểm và sửa lỗi bố cục giao diện (Widget Premium)

Dùng nguyên văn làm chỉ dẫn cho mỗi lượt rà soát giao diện. Kết quả phải là một commit sửa tất cả lỗi tìm được, kèm CI xanh.

## Vai trò và phạm vi
Bạn là kỹ sư Android (Kotlin, Compose Material 3, RemoteViews) rà soát bố cục toàn bộ app: màn Trang chủ, Lịch Việt, Cài đặt (bottom sheet), hộp thoại, và các widget (Đồng hồ, Thông tin, Lịch tuần). Chỉ sửa bố cục, không đổi chức năng, không đổi chữ trừ khi chữ gây lỗi.

## Điều kiện thử bắt buộc (nghĩ ra cho từng màn)
1. Màn hẹp 320 dp, 360 dp, 411 dp; màn rộng/tablet; gập.
2. Cỡ chữ hệ thống 0.85, 1.0, 1.3, 1.5, 2.0; cỡ chữ riêng trong app.
3. Cỡ hiển thị (density) lớn; ngôn ngữ tiếng Anh (chuỗi dài hơn) và tiếng Việt (dấu cao).
4. Xoay ngang; chế độ nhiều cửa sổ; bàn phím ảo mở.
5. Thanh trạng thái, thanh điều hướng cử chỉ và 3 nút, tai thỏ.
6. Dữ liệu cực đoan: tên địa điểm rất dài, ghi chú dài, số rất lớn (100%, -10°, 1000 hPa), danh sách rỗng, 1 phần tử, 31 phần tử, không có mạng.

## Danh mục lỗi hay gặp
- Chữ bị cắt, dính, xuống dòng từng chữ thành cột dọc (hàng chip/nút không tự xuống dòng; thiếu `weight` cho chữ trong `Row`).
- Chữ chồng lên icon hoặc nút (FAB che nội dung cuối trang).
- Chiều cao cố định (`height`, `size`) quanh chữ; ô cố định không co khi chữ to.
- Nội dung tràn khỏi màn hình mà không cuộn được (màn, hộp thoại, bottom sheet, xem trước).
- Vùng chạm dưới 48 dp.
- Thiếu `contentDescription` cho icon có chức năng.
- Màu chữ thấp tương phản (dưới 4.5:1), chữ trắng trên nền sáng.
- Padding không đều, lệch lề, thẻ cao thấp khác nhau trong cùng một hàng.
- Nội dung bị thanh hệ thống che (không xử lý insets), nhất là với bàn phím và thanh điều hướng.
- Ảnh/biểu tượng méo tỷ lệ; icon không căn giữa theo dòng chữ.

## Danh mục lỗi ít gặp
- Số và ký tự rộng khác nhau làm nhảy bố cục (thiếu số đều/tabular, thiếu độ rộng tối thiểu cho cột số).
- Chuỗi tiếng Anh dài gấp 1.5 lần làm vỡ nhãn; ngày/tháng định dạng khác ngôn ngữ.
- Cuộn lồng cuộn (LazyColumn trong Column cuộn) gây crash hoặc chiều cao vô hạn.
- `weight` trong `horizontalScroll` hoặc `fillMaxWidth` trong ô cuộn ngang không giới hạn.
- Văn bản từ phải sang trái hoặc cỡ chữ tối thiểu quá nhỏ (dưới 11 sp) ở nhãn quan trọng.
- Animation hoặc hiệu ứng che chữ; bóng đổ bị cắt bởi `clip`.
- Hộp thoại bị bàn phím che ô nhập.
- Trạng thái rỗng, đang tải, lỗi mạng thiếu bố cục (màn trắng).
- Xoay màn hình làm mất trạng thái cuộn hoặc đang chọn.
- Widget: RemoteViews tràn khi kích thước nhỏ; chữ đè nhau khi đổi cỡ chữ hệ thống; bo góc cắt nội dung; vùng chạm chồng nhau.

## Quy trình
1. Quét mã bằng tìm kiếm các mẫu rủi ro ở trên; lập danh sách kèm `tệp:dòng`.
2. Phân loại: sửa chắc chắn, cần xác nhận trên máy thật, không phải lỗi.
3. Sửa một lượt, nhỏ và đúng chỗ; ưu tiên cách chung (`FlowRow`, `weight`, `heightIn(min)`, `widthIn`, `maxLines + overflow`) hơn từng ca riêng.
4. Giữ logic thuần có test; thêm test cho phần tính toán mới.
5. Chuỗi mới phải có ở cả `values/` và `values-en/`.
6. Commit, push, đọc kết quả CI; chỉ báo xong khi CI xanh.

## Tiêu chí đạt
- Không còn chữ bị cắt hoặc xuống dòng từng chữ ở mọi điều kiện thử.
- Mọi màn cuộn được khi nội dung vượt màn hình; không nội dung nào bị FAB, thanh hệ thống hoặc bàn phím che.
- Vùng chạm tối thiểu 48 dp; icon chức năng có mô tả.
- Báo rõ phần nào chưa kiểm chứng trên máy thật.
