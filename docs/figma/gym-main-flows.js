// =====================================================================
// SPEC WIREFRAME LO-FI – Bước 7 – Nhóm 11
// Dùng chung cho 2 bộ dựng: plugin Figma và bản xem trước HTML.
// Mỗi màn hình là dữ liệu: khối (block) xếp dọc; {to:"ID"} = liên kết prototype;
// {m:n} = điểm chú thích số n.
// =====================================================================
const H1 = (t, o) => ["h1", t, o || {}];
const H2 = (t, o) => ["h2", t, o || {}];
const H3 = (t, o) => ["h3", t, o || {}];
const T = (t, o) => ["t", t, o || {}];
const TM = (t, o) => ["tm", t, o || {}];
const TB = (t, o) => ["tb", t, o || {}];
const NUM = (t, o) => ["num", t, o || {}];
const IMG = (h, label, o) => ["img", h, label, o || {}];
const CARD = (blocks, o) => ["card", blocks, o || {}];
const ROW = (blocks, o) => ["row", blocks, o || {}];
const COL = (blocks, o) => ["col", blocks, o || {}];
const COLS = (cols, o) => ["cols", cols, o || {}];
const BTN = (label, kind, o) => ["btn", label, kind || "p", o || {}];
const INPUT = (label, ph, unit, o) => ["input", label, ph, unit || "", o || {}];
const CHIPS = (labels, sel, o) => ["chips", labels, sel || [], o || {}];
const TABS = (labels, sel, o) => ["tabs", labels, sel || 0, o || {}];
const LIST = (items, o) => ["list", items, o || {}];
const BADGE = (t, o) => ["badge", t, o || {}];
const PROG = (pct, l, r, o) => ["progress", pct, l || "", r || "", o || {}];
const KPIS = (items, o) => ["kpis", items, o || {}];
const CHART = (h, label, o) => ["chart", h, label, o || {}];
const TABLE = (cols, rows, o) => ["table", cols, rows, o || {}];
const ICON = (name, label, o) => ["icon", name, label || "", o || {}];
const SP = (h) => ["sp", h || 8, {}];
const DIV = () => ["div", 0, {}];
const STEP = (n, cur, o) => ["stepper", n, cur, o || {}];
const CHECK = (label, on, o) => ["check", label, !!on, o || {}];
const RADIO = (items, sel, o) => ["radio", items, sel, o || {}];
const QR = (size, o) => ["qr", size, o || {}];
const CAM = (h, label, o) => ["cam", h, label, o || {}];
const SPIN = (label, o) => ["spin", label, o || {}];
const NOTE = (t, o) => ["callout", t, o || {}];

// ---------------------------------------------------------------------
// MÀN HÌNH
// platform: m (mobile 390×844) · w (web 1440×1024) · k (kiosk 1080×1920) · lw (landing desktop) · lm (landing mobile)
// ---------------------------------------------------------------------
const SCREENS = [
  // ===== ONBOARDING =====
  { id: "MB-01", title: "Chào mừng", uc: "—", p: "m", status: true, body: [
    SP(40), IMG(300, "Minh hoạ: người mới tập cùng PT"), SP(8),
    H1("Tập đúng cách, tiến bộ mỗi tuần"),
    T("Kế hoạch tập gợi ý theo mục tiêu của bạn, check-in bằng khuôn mặt, theo dõi chỉ số cơ thể ở một nơi."),
    STEP(3, 0), SP(16),
    BTN("Tạo tài khoản", "p", { to: "MB-02" }), BTN("Tôi đã có tài khoản", "s", { to: "MB-04" }),
  ] },
  { id: "MB-02", title: "Đăng ký", uc: "AUTH-01", p: "m", appbar: { title: "Tạo tài khoản", back: "MB-01" }, body: [
    INPUT("Họ và tên", "VD: Nguyễn Thu Hà"), INPUT("Số điện thoại", "VD: 0912 345 678"), INPUT("Mật khẩu", "Tối thiểu 8 ký tự"),
    CHECK("Tôi đồng ý với Điều khoản và Chính sách quyền riêng tư", true),
    SP(120), BTN("Tiếp tục", "p", { to: "MB-03" }), TM("Đã có tài khoản? Đăng nhập", { align: "center" }),
  ] },
  { id: "MB-03", title: "Xác thực OTP", uc: "AUTH-09", p: "m", appbar: { title: "Xác thực số điện thoại", back: "MB-02" }, body: [
    T("Nhập mã 6 số đã gửi tới 0912 *** 678"),
    ROW([["otp", 6, {}]], { justify: "CENTER" }), TM("Gửi lại mã sau 00:45", { align: "center" }),
    SP(260), BTN("Xác nhận", "p", { to: "MB-05" }),
  ] },
  { id: "MB-04", title: "Đăng nhập", uc: "AUTH-02", p: "m", appbar: { title: "Đăng nhập", back: "MB-01" }, body: [
    INPUT("Số điện thoại", "0912 345 678"), INPUT("Mật khẩu", "••••••••"),
    TM("Quên mật khẩu?", { align: "right" }), SP(200),
    BTN("Đăng nhập", "p", { to: "MB-05" }),
  ] },
  // ===== HOME =====
  { id: "MB-05", title: "Trang chủ “Hôm nay”", uc: "PLAN-08, PLAN-17, PKG-04", p: "m", nav: "Home",
    appbar: { title: "Chào buổi sáng, Hà", sub: "Thứ Tư, 16/12", action: "bell", actionTo: "MB-25", root: true }, body: [
    CARD([TM("BUỔI HÔM NAY"), H2("Ngày 2 · Thân dưới"), T("5 bài · khoảng 45 phút"), BTN("Bắt đầu buổi tập", "p", { to: "MB-11" })], { m: 1 }),
    ROW([CARD([TM("CHUỖI TUẦN TẬP"), NUM("3 tuần"), TM("2/3 buổi tuần này")], { grow: true, to: "MB-17" }), CARD([TM("CÂN NẶNG"), NUM("62,4 kg"), TM("−0,8 kg so với lần trước")], { grow: true, to: "MB-15" })], { m: 2 }),
    CARD([ROW([TB("Gói 3 tháng"), BADGE("Còn 5 ngày")], { justify: "SPACE_BETWEEN" }), PROG(94, "Đã dùng 85/90 ngày", ""), BTN("Gia hạn gói", "s", { to: "MB-18" })], { m: 3 }),
    CARD([ROW([ICON("sparkles"), COL([TB("Chưa có kế hoạch tuần tới?"), TM("Tạo lại kế hoạch theo mục tiêu mới")], { grow: true }), ICON("chevron-right")])], { to: "MB-06" }),
  ], notes: ["Thẻ buổi hôm nay là thứ đầu tiên mắt nhìn thấy – 1 nút chính duy nhất trên màn hình.", "Hai chỉ số động lực đặt cạnh nhau, chạm để xem chi tiết.", "Trạng thái gói chỉ nổi lên khi sắp hết hạn (≤ 7 ngày)."] },
  // ===== UF-1 PLAN-03 =====
  { id: "MB-06", title: "Hồ sơ tập luyện (bước 2/4)", uc: "PLAN-01", p: "m", appbar: { title: "Hồ sơ tập luyện", back: "MB-05", action: "x" }, body: [
    STEP(4, 1), H2("Mục tiêu chính của bạn là gì?"), TM("Chọn 1 mục tiêu. Bạn có thể đổi sau."),
    RADIO([["Giảm mỡ", "Giảm cân, săn chắc hơn"], ["Tăng cơ", "Tăng khối lượng cơ"], ["Sức khoẻ chung", "Duy trì vận động đều đặn"], ["Sức bền", "Chạy, đạp xe, thể lực"]], 0),
    H3("Mỗi tuần bạn tập được mấy buổi?"), CHIPS(["2 buổi", "3 buổi", "4 buổi", "5+ buổi"], [1]),
    H3("Mỗi buổi tối đa bao lâu?"), CHIPS(["30 phút", "45 phút", "60 phút", "90 phút"], [1], { m: 1 }),
    SP(8), BTN("Tiếp tục", "p", { to: "MB-07" }), TM("Đã lưu nháp tự động", { align: "center" }),
  ], notes: ["Thời lượng tối đa = maxSessionMinutes; AI sẽ không sinh buổi dài hơn giá trị này."] },
  { id: "MB-07", title: "Chọn kiểu lịch tập", uc: "PLAN-03", p: "m", appbar: { title: "Chọn kiểu lịch tập", back: "MB-06" }, body: [
    T("Có 2 kiểu lịch phù hợp với 3 buổi/tuần. Chọn kiểu bạn thấy dễ theo."),
    CARD([ROW([TB("Toàn thân × 3"), BADGE("Đề xuất")], { justify: "SPACE_BETWEEN" }), TM("Mỗi buổi tập đủ nhóm cơ. Phù hợp người mới."), ROW([TM("T2 · T4 · T6"), TM("~45 phút")], { justify: "SPACE_BETWEEN" })], { selected: true, m: 1 }),
    CARD([TB("Trên – Dưới"), TM("Xen kẽ thân trên và thân dưới."), ROW([TM("T2 · T4 · T6"), TM("~45 phút")], { justify: "SPACE_BETWEEN" })]),
    SP(140), BTN("Tạo kế hoạch", "p", { to: "MB-08" }),
  ], notes: ["Chỉ hiện màn này khi ≥ 2 kiểu lịch đạt điều kiện; phương án đề xuất được chọn sẵn."] },
  { id: "MB-08", title: "Đang tạo kế hoạch", uc: "PLAN-03", p: "m", status: true, body: [
    SP(180), SPIN("Đang tạo kế hoạch cho bạn…"),
    T("Đang dùng chỉ số InBody ngày 02/12 và mục tiêu Giảm mỡ", { align: "center" }),
    CARD([CHECK("Đọc chỉ số cơ thể", true), CHECK("Chọn bài theo mục tiêu", true), CHECK("Kiểm tra thời lượng ≤ 45 phút", false)], { m: 1 }),
    SP(120), BTN("Huỷ và về Trang chủ", "g", { to: "MB-05" }),
  ], notes: ["Hiển thị tiến trình theo bước để giảm lo lắng khi chờ AI (5–15 giây)."] },
  { id: "MB-09", title: "Kết quả kế hoạch AI", uc: "PLAN-03, NFR-04", p: "m", key: true, appbar: { title: "Kế hoạch của bạn", back: "MB-07" }, body: [
    CARD([TM("KẾ HOẠCH 4 TUẦN · GIẢM MỠ"), H2("Toàn thân × 3 buổi/tuần"), ROW([TM("~45 phút/buổi"), TM("12 buổi"), TM("Bắt đầu T2, 21/12")], { justify: "SPACE_BETWEEN" })], { m: 1 }),
    NOTE("Dựa trên chỉ số InBody ngày 02/12. Đo lại để kế hoạch chính xác hơn.", { m: 2 }),
    TABS(["Tuần 1", "Tuần 2", "Tuần 3", "Tuần 4"], 0, { m: 3 }),
    LIST([["T2 · Ngày 1 · Toàn thân A", "5 bài · 44 phút", "chevron-right"], ["T4 · Ngày 2 · Toàn thân B", "5 bài · 45 phút", "chevron-right"], ["T6 · Ngày 3 · Toàn thân C", "6 bài · 43 phút", "chevron-right"]], { m: 4 }),
    ROW([ICON("info"), TM("AI gợi ý, không thay thế tư vấn y tế · Xem lưu ý", { grow: true })], { m: 5, to: "MB-09b" }),
    BTN("Áp dụng kế hoạch", "p", { to: "MB-09b", m: 6 }), BTN("Tạo lại", "g"),
  ], notes: ["Tóm tắt kế hoạch: mục tiêu, kiểu lịch, thời lượng, ngày bắt đầu – trả lời “kế hoạch này là gì” trong 1 cái nhìn.", "Minh bạch nguồn dữ liệu (BodyAssessment) – tăng niềm tin vào gợi ý AI.", "Tab tuần: xem trước mà không phải cuộn dài.", "Mỗi buổi 1 dòng: ngày, tên, số bài, thời lượng (đã kiểm tra ≤ maxSessionMinutes). Chạm để xem bài.", "Dòng miễn trừ NFR-04 luôn hiển thị phía trên nút chính.", "Nút chính ở vùng ngón cái. Bấm → modal Lưu ý an toàn (lần đầu)."] },
  { id: "MB-09b", title: "Kết quả kế hoạch + Lưu ý an toàn", uc: "NFR-04", p: "m", appbar: { title: "Kế hoạch của bạn" }, overlay: { type: "modal", blocks: [
    ICON("info"), H2("Lưu ý an toàn trước khi áp dụng"),
    T("Kế hoạch này do AI gợi ý dựa trên mục tiêu và chỉ số bạn cung cấp. Nó không thay thế tư vấn của bác sĩ hay huấn luyện viên. Hãy dừng tập và nghỉ ngơi nếu thấy đau, chóng mặt hoặc khó thở."),
    CHECK("Tôi đã đọc và hiểu lưu ý này", true), BTN("Áp dụng kế hoạch", "p", { to: "MB-10" }), BTN("Nhờ PT xem trước", "g"),
  ] }, body: [CARD([TM("KẾ HOẠCH 4 TUẦN"), H2("Toàn thân × 3 buổi/tuần")]), ["lines", 6, {}]] },
  { id: "MB-10", title: "Lịch tuần (có buổi đã dời)", uc: "PLAN-08, PLAN-12", p: "m", nav: "Schedule", appbar: { title: "Lịch tập", root: true }, body: [
    TABS(["Tuần này", "Tuần sau"], 0),
    ["week", 7, { done: [0], today: 2, moved: 4 }],
    NOTE("Buổi thứ Năm đã được dời sang thứ Bảy vì bạn chưa tập hôm qua. Không sao, cứ tiếp tục nhé.", { m: 1 }),
    LIST([["T2 · Toàn thân A", "Đã hoàn thành", "check"], ["T4 · Toàn thân B", "Hôm nay · 45 phút", "chevron-right", { to: "MB-11" }], ["T7 · Toàn thân C", "Đã dời từ T5", "chevron-right"]], { m: 2 }),
  ], notes: ["Thông báo lùi lịch (UC-PLAN-12) dùng câu trung tính, không trách.", "Badge “Đã dời” phân biệt với buổi bỏ lỡ."] },
  // ===== UF-4 workout =====
  { id: "MB-11", title: "Buổi tập hôm nay", uc: "PLAN-08, PLAN-10", p: "m", key: true, appbar: { title: "Ngày 2 · Thân dưới", back: "MB-05", action: "info" }, body: [
    CARD([ROW([COL([TM("TIẾN ĐỘ"), NUM("1/5 bài")]), COL([TM("THỜI GIAN"), NUM("12:40")]), COL([TM("ƯỚC TÍNH"), NUM("45′")])], { justify: "SPACE_BETWEEN" }), PROG(20, "", "")], { m: 1 }),
    ["ex", "Squat với tạ đòn", "4 hiệp × 8–10 lần · Nghỉ 90 giây", "done", { m: 2 }],
    ["ex", "Romanian deadlift", "3 hiệp × 10 lần · Nghỉ 90 giây", "current", { m: 3, to: "MB-12", swapTo: "MB-13" }],
    ["ex", "Bulgarian split squat", "3 hiệp × 10 lần mỗi chân", "swapped", { m: 4 }],
    ["ex", "Hip thrust", "3 hiệp × 12 lần · Nghỉ 60 giây", "todo", {}],
    BTN("Tiếp tục bài 2", "p", { to: "MB-12", m: 5 }),
  ], notes: ["Thanh tóm tắt cố định: tiến độ, thời gian đã tập, ước tính – người dùng biết “còn bao lâu”.", "Bài đã xong: thu gọn, mờ, có dấu tick – giảm nhiễu thị giác.", "Bài hiện tại nổi bật nhất; nút Đổi bài (48×48) nằm ngay trên thẻ, không phải vào màn con.", "Bài đã đổi ghi rõ “Đã đổi từ …” để người dùng và PT không mất dấu.", "1 nút chính cố định đáy màn hình, trong vùng ngón cái."] },
  { id: "MB-13", title: "Đổi bài (bottom sheet)", uc: "PLAN-10", p: "m", key: true, appbar: { title: "Ngày 2 · Thân dưới" }, body: [
    ["ex", "Squat với tạ đòn", "4 hiệp × 8–10 lần", "done", {}], ["ex", "Romanian deadlift", "3 hiệp × 10 lần", "current", {}], ["lines", 4, {}],
  ], overlay: { type: "sheet", blocks: [
    H2("Đổi bài tập", { m: 1 }), TM("Thay cho: Romanian deadlift · cùng nhóm Đùi sau, Mông"),
    RADIO([["Hip hinge với tạ đơn", "Tạ đơn · khi khu tạ đòn đang bận"], ["Máy gập chân nằm", "Máy · dễ giữ tư thế"], ["Good morning", "Tạ đòn nhẹ · tập trung kỹ thuật"]], 0, { m: 2 }),
    TM("Số hiệp, số lần và thời gian nghỉ được giữ nguyên.", { m: 3 }),
    BTN("Đổi sang bài này", "p", { to: "MB-11", m: 4 }),
  ] }, notes: ["Sheet mở ngay tại buổi tập, nền phía sau vẫn thấy → người dùng không mất ngữ cảnh.", "Chỉ 3 lựa chọn cùng nhóm cơ, mỗi lựa chọn 1 dòng lý do (luật Hick).", "Cam kết rõ: số hiệp/lần giữ nguyên → không phải tính lại.", "Lựa chọn đầu chọn sẵn → đổi chỉ cần 1 chạm."] },
  { id: "MB-12", title: "Chi tiết bài + ghi set", uc: "PLAN-09, EXE-01", p: "m", appbar: { title: "Romanian deadlift", back: "MB-11", action: "swap", actionTo: "MB-13" }, body: [
    IMG(200, "Video/ảnh động hướng dẫn tư thế"), TM("Đùi sau · Mông · Lưng dưới"),
    TABLE(["Hiệp", "Mức tạ (kg)", "Số lần", ""], [["1", "40", "10", "✓"], ["2", "40", "10", "✓"], ["3", "40", "—", "○"]]),
    ROW([TM("Nghỉ giữa hiệp"), NUM("01:12")], { justify: "SPACE_BETWEEN" }),
    BTN("Hoàn thành hiệp 3", "p"), BTN("Kết thúc buổi", "s", { to: "MB-14" }),
  ] },
  { id: "MB-14", title: "Hoàn thành buổi tập", uc: "PLAN-09, PLAN-17", p: "m", status: true, body: [
    SP(80), ICON("check", "", { big: true, align: "center" }), H1("Xong buổi 2 tuần này!", { align: "center" }),
    T("Bạn đã tập 46 phút, hoàn thành 5/5 bài.", { align: "center" }),
    ROW([CARD([TM("CHUỖI TUẦN"), NUM("3 tuần")], { grow: true }), CARD([TM("BUỔI TIẾP"), NUM("Thứ Bảy")], { grow: true })]),
    INPUT("Buổi tập hôm nay thế nào?", "Dễ · Vừa sức · Khó"), SP(40), BTN("Về Trang chủ", "p", { to: "MB-05" }),
  ] },
  // ===== BODY =====
  { id: "MB-15", title: "Hồ sơ cơ thể + biểu đồ", uc: "BODY-06", p: "m", nav: "Body", appbar: { title: "Cơ thể", root: true, action: "plus", actionTo: "MB-16" }, body: [
    ROW([CARD([TM("CÂN NẶNG"), NUM("62,4 kg"), TM("−0,8 kg")], { grow: true }), CARD([TM("% MỠ"), NUM("22,5 %"), TM("−0,4 %")], { grow: true })]),
    CHIPS(["4 tuần", "12 tuần", "Tất cả"], [1]), CHART(180, "Biểu đồ cân nặng & % mỡ (2 đường)"),
    LIST([["Lần đo 16/12", "Tự nhập · 62,4 kg", "chevron-right"], ["Lần đo 02/12", "InBody tại phòng", "chevron-right"]]),
    CARD([ROW([ICON("image"), COL([TB("Ảnh tiến trình"), TM("So sánh trước/sau với nhận xét AI")], { grow: true }), ICON("chevron-right")])], { to: "MB-27" }),
  ] },
  { id: "MB-16", title: "Nhập chỉ số", uc: "BODY-02, BODY-05", p: "m", appbar: { title: "Nhập chỉ số hôm nay", back: "MB-15" }, body: [
    CHIPS(["Tự nhập", "Đo InBody tại phòng"], [0]),
    INPUT("Cân nặng *", "62,5", "kg"), INPUT("% mỡ cơ thể", "VD: 22,5", "%"), INPUT("Khối lượng cơ", "VD: 24,1", "kg"), INPUT("Vòng eo", "VD: 72", "cm"),
    TM("* Bắt buộc. Các chỉ số khác có thể bổ sung sau."), SP(40), BTN("Lưu chỉ số", "p", { to: "MB-15" }),
  ] },
  { id: "MB-17", title: "Chuyên cần & chuỗi tuần tập", uc: "PLAN-17", p: "m", appbar: { title: "Chuyên cần", back: "MB-05" }, body: [
    CARD([TM("CHUỖI TUẦN TẬP"), NUM("3 tuần liên tiếp"), TM("Đạt mục tiêu ≥ 2 buổi/tuần")]),
    ["heat", 12, {}], TM("Mỗi ô là 1 tuần; ô đậm = đạt mục tiêu tuần"),
    LIST([["Tháng 12", "7 buổi · 5 giờ 20 phút", ""], ["Tháng 11", "10 buổi · 7 giờ 40 phút", ""]]),
  ] },
  { id: "MB-27", title: "Ảnh tiến trình & so sánh AI", uc: "BODY-08, BODY-09", p: "m", key: true, priority: "S", appbar: { title: "So sánh tiến trình", back: "MB-15", action: "lock" }, body: [
    ROW([TM("02/11/2026", { grow: true, align: "center" }), TM("14/12/2026", { grow: true, align: "center" })]),
    ["imgs", 300, ["Ảnh trước", "Ảnh sau"], { m: 1 }],
    CHIPS(["Mặt trước", "Mặt bên", "Mặt sau"], [0], { m: 2 }),
    CARD([ROW([ICON("sparkles"), TB("Nhận xét từ AI")]), T("Đường eo trông gọn hơn so với 6 tuần trước. Tư thế vai cân đối hơn. Thay đổi nhỏ nhưng đều đặn là dấu hiệu tốt – hãy giữ nhịp 3 buổi/tuần."), TM("Nhận xét chỉ dựa trên ảnh, có thể bị ảnh hưởng bởi ánh sáng và góc chụp.")], { m: 3 }),
    ROW([BTN("Chụp ảnh mới", "s", { grow: true }), BTN("Chia sẻ với PT", "p", { grow: true })], { m: 4 }),
  ], notes: ["2 ảnh đặt cạnh nhau cùng kích thước, cùng góc chụp, ngày ghi phía trên – so sánh bằng mắt dễ nhất.", "Đổi góc chụp bằng chip, không rời màn hình.", "Nhận xét AI dùng ngôn từ trung tính, mô tả thay đổi, không bình luận ngoại hình; kèm giới hạn của AI (NFR-04).", "Ảnh mặc định riêng tư (icon khoá); chia sẻ là hành động chủ động."] },
  // ===== UF-2 PAY =====
  { id: "MB-18", title: "Danh sách gói tập", uc: "PKG-01", p: "m", appbar: { title: "Gói tập", back: "MB-05" }, body: [
    CHIPS(["Tất cả", "Có PT", "Theo tháng"], [0]),
    CARD([ROW([TB("Gói 1 tháng"), NUM("600.000đ")], { justify: "SPACE_BETWEEN" }), TM("Không giới hạn buổi · Tủ đồ")], {}),
    CARD([ROW([TB("Gói 3 tháng"), BADGE("Phổ biến")], { justify: "SPACE_BETWEEN" }), NUM("1.500.000đ"), TM("≈ 16.700đ/ngày · Tiết kiệm 300.000đ")], { selected: true, to: "MB-19" }),
    CARD([ROW([TB("Gói 3 tháng + 8 buổi PT"), NUM("3.900.000đ")], { justify: "SPACE_BETWEEN" }), TM("Kèm kế hoạch được PT duyệt")]),
  ] },
  { id: "MB-19", title: "Chi tiết gói", uc: "PKG-02, PKG-03", p: "m", appbar: { title: "Gói 3 tháng", back: "MB-18" }, body: [
    IMG(160, "Ảnh phòng tập"), H2("Gói 3 tháng · Không giới hạn"), NUM("1.500.000đ"),
    LIST([["Tập không giới hạn 90 ngày", "", "check"], ["Kế hoạch tập AI + PT duyệt", "", "check"], ["Check-in bằng khuôn mặt", "", "check"], ["Bảo lưu tối đa 15 ngày", "", "check"]]),
    TM("Gói mới bắt đầu ngay sau khi gói hiện tại hết hạn (21/12)."), SP(16), BTN("Đăng ký gói này", "p", { to: "MB-20" }),
  ] },
  { id: "MB-20", title: "Thanh toán", uc: "PAY-01, PAY-02", p: "m", appbar: { title: "Thanh toán", back: "MB-19" }, body: [
    CARD([ROW([TB("Gói 3 tháng"), T("1.500.000đ")], { justify: "SPACE_BETWEEN" }), TM("21/12/2026 → 21/03/2027")]),
    ROW([INPUT("Mã khuyến mãi", "VD: NAMMOI", "", { grow: true }), BTN("Áp dụng", "s")], { align: "MAX" }),
    TM("Đã áp dụng NAMMOI: −150.000đ"),
    H3("Phương thức"), RADIO([["Ví điện tử", "Chuyển sang ứng dụng ví"], ["Thẻ ngân hàng / ATM", "Cổng thanh toán"], ["Quét mã chuyển khoản", "Ứng dụng ngân hàng"]], 0),
    DIV(), ROW([TB("Tổng thanh toán"), NUM("1.350.000đ")], { justify: "SPACE_BETWEEN" }),
    BTN("Thanh toán 1.350.000đ", "p", { to: "MB-21" }), TM("Giữ gói cho bạn trong 15 phút", { align: "center" }),
  ] },
  { id: "MB-21", title: "Đang xử lý thanh toán", uc: "PAY-01 (IPN)", p: "m", status: true, body: [
    SP(200), SPIN("Đang xác nhận thanh toán…"),
    T("Thường mất dưới 1 phút. Bạn có thể ở lại hoặc rời màn hình, chúng tôi sẽ báo khi xong.", { align: "center" }),
    CARD([ROW([TM("Mã giao dịch"), TB("GD-20261216-0148")], { justify: "SPACE_BETWEEN" }), ROW([TM("Số tiền"), TB("1.350.000đ")], { justify: "SPACE_BETWEEN" })]),
    SP(120), BTN("Về Trang chủ", "g", { to: "MB-22" }),
  ] },
  { id: "MB-22", title: "Thanh toán thành công", uc: "PAY-01", p: "m", status: true, body: [
    SP(100), ICON("check", "", { big: true, align: "center" }), H1("Đăng ký thành công", { align: "center" }),
    T("Gói 3 tháng bắt đầu từ 21/12/2026.", { align: "center" }),
    CARD([ROW([TM("Mã giao dịch"), TB("GD-20261216-0148")], { justify: "SPACE_BETWEEN" }), ROW([TM("Đã thanh toán"), TB("1.350.000đ")], { justify: "SPACE_BETWEEN" })]),
    SP(160), BTN("Về Trang chủ", "p", { to: "MB-05" }), BTN("Xem hoá đơn", "g"),
  ] },
  { id: "MB-22b", title: "Thanh toán chưa thành công", uc: "PAY-01 (lỗi)", p: "m", status: true, body: [
    SP(100), ICON("alert-triangle", "", { big: true, align: "center" }), H1("Thanh toán chưa thành công", { align: "center" }),
    T("Giao dịch đã bị huỷ trên cổng thanh toán. Bạn chưa bị trừ tiền. Gói vẫn được giữ đến 14:32.", { align: "center" }),
    SP(220), BTN("Thanh toán lại", "p", { to: "MB-20" }), BTN("Chọn phương thức khác", "s", { to: "MB-20" }),
  ] },
  // ===== CHECK-IN =====
  { id: "MB-23", title: "Mã QR check-in", uc: "CHK-02", p: "m", nav: "CheckIn", appbar: { title: "Check-in", root: true }, body: [
    TABS(["Mã QR", "Khuôn mặt"], 0), SP(16), QR(240, { align: "center" }), T("Đưa mã vào máy quét ở quầy", { align: "center" }),
    TM("Mã tự đổi sau 00:28 · Dùng được cả khi mất mạng", { align: "center" }),
    CARD([ROW([ICON("face-scan"), COL([TB("Check-in nhanh hơn bằng khuôn mặt"), TM("Chỉ cần đứng trước Kiosk")], { grow: true }), ICON("chevron-right")])], { to: "MB-24" }),
  ] },
  { id: "MB-24", title: "Đăng ký khuôn mặt", uc: "AUTH-07", p: "m", appbar: { title: "Đăng ký khuôn mặt", back: "MB-23" }, body: [
    CAM(360, "Đặt khuôn mặt vào khung"), T("Nhìn thẳng, đủ sáng, bỏ khẩu trang và kính râm.", { align: "center" }),
    CHECK("Tôi đồng ý cho phòng tập lưu dữ liệu khuôn mặt để check-in. Có thể xoá bất cứ lúc nào.", true),
    BTN("Chụp và lưu", "p"), BTN("Để sau", "g", { to: "MB-23" }),
  ] },
  // ===== NOTI / ACCOUNT =====
  { id: "MB-25", title: "Thông báo", uc: "NOTI-01", p: "m", appbar: { title: "Thông báo", back: "MB-05" }, body: [
    TABS(["Tất cả", "Lịch tập", "Gói tập"], 0),
    LIST([["Buổi thứ Năm đã dời sang thứ Bảy", "Lịch tập · 2 giờ trước", "", { to: "MB-10" }], ["Gói tập còn 5 ngày", "Gia hạn để không bị gián đoạn · Hôm qua", "", { to: "MB-18" }], ["PT Minh đã duyệt kế hoạch của bạn", "Kế hoạch · 12/12", ""], ["Đã lâu không gặp bạn ở phòng tập", "Bắt đầu lại với buổi 30 phút nhé · 05/12", ""]], { avatar: true }),
  ] },
  { id: "MB-26", title: "Tài khoản", uc: "AUTH-05, PKG-04", p: "m", nav: "Account", appbar: { title: "Tài khoản", root: true }, body: [
    ROW([["avatar", 64, {}], COL([H2("Nguyễn Thu Hà"), TM("0912 345 678")], { grow: true })]),
    CARD([ROW([TB("Gói 3 tháng"), BADGE("Đang hoạt động")], { justify: "SPACE_BETWEEN" }), TM("Hết hạn 21/03/2027"), ROW([BTN("Gia hạn", "s", { grow: true, to: "MB-18" }), BTN("Bảo lưu", "g", { grow: true })])]),
    LIST([["Hồ sơ tập luyện", "", "chevron-right", { to: "MB-06" }], ["Dữ liệu khuôn mặt", "", "chevron-right", { to: "MB-24" }], ["Lịch sử thanh toán", "", "chevron-right"], ["Thông báo & quyền riêng tư", "", "chevron-right"], ["Đăng xuất", "", "log-out"]]),
  ] },

  // ===== TRAINER MOBILE =====
  { id: "TR-01", title: "Hôm nay (PT)", uc: "PLAN-18, APPT-06", p: "m", tnav: "Today", appbar: { title: "Chào anh Minh", sub: "Thứ Tư, 16/12", action: "bell", root: true }, body: [
    ROW([CARD([TM("BUỔI DẠY"), NUM("4")], { grow: true }), CARD([TM("CHỜ DUYỆT"), NUM("3")], { grow: true, to: "TP-01" }), CARD([TM("CẦN CHÚ Ý"), NUM("2")], { grow: true, to: "TR-02" })]),
    H3("Lịch dạy hôm nay"), LIST([["17:00 · Nguyễn Thu Hà", "Toàn thân B · Buổi 5/12", "chevron-right", { to: "TR-03" }], ["18:30 · Trần Đức Huy", "Đẩy – Kéo · Buổi 9/24", "chevron-right"], ["20:00 · Lê Thảo", "Buổi đánh giá đầu vào", "chevron-right"]], { avatar: true }),
    H3("Việc cần làm"), LIST([["Duyệt kế hoạch của Phạm An", "Gửi 2 giờ trước", "chevron-right", { to: "TP-02" }]]),
  ] },
  { id: "TR-02", title: "Học viên phụ trách", uc: "PLAN-18", p: "m", tnav: "Clients", appbar: { title: "Học viên", root: true, action: "search" }, body: [
    CHIPS(["Tất cả (18)", "Vắng ≥ 7 ngày (2)", "Chờ duyệt (3)"], [1]),
    LIST([["Lê Văn Nam", "Vắng 9 ngày · Gói còn 40 ngày", "chevron-right"], ["Đỗ Mai", "Vắng 7 ngày · Gói còn 12 ngày", "chevron-right"]], { avatar: true }),
    NOTE("Gợi ý: nhắn hỏi thăm thay vì nhắc lịch. Học viên vắng lâu thường cần được khích lệ hơn là bị nhắc."),
  ] },
  { id: "TR-03", title: "Chi tiết học viên", uc: "PLAN-18, BODY-06", p: "m", appbar: { title: "Nguyễn Thu Hà", back: "TR-01", action: "message" }, body: [
    ROW([CARD([TM("CHUYÊN CẦN"), NUM("10/12")], { grow: true }), CARD([TM("CÂN NẶNG"), NUM("62,4 kg")], { grow: true }), CARD([TM("% MỠ"), NUM("22,5")], { grow: true })]),
    CHART(140, "Biểu đồ tiến độ"), H3("Kế hoạch hiện tại"),
    LIST([["Toàn thân × 3 · Tuần 2/4", "Đã đổi 2 bài tuần này", "chevron-right"], ["Ghi chú của PT", "Đầu gối trái hơi yếu, tránh nhảy", "chevron-right"]]),
    BTN("Chỉnh kế hoạch", "s"),
  ] },

  // ===== TRAINER PORTAL (web) =====
  { id: "TP-01", title: "Kế hoạch chờ duyệt", uc: "PLAN-07", p: "w", menu: "tp", active: "Kế hoạch chờ duyệt", pageTitle: "Kế hoạch chờ duyệt", body: [
    ROW([CHIPS(["Chờ duyệt (3)", "Đã duyệt", "Đã trả lại"], [0]), INPUT("", "Tìm học viên…", "", { w: 320 })], { justify: "SPACE_BETWEEN" }),
    TABLE(["Học viên", "Mục tiêu", "Kiểu lịch", "Gửi lúc", "Cảnh báo", ""], [["Phạm An", "Tăng cơ", "Trên – Dưới × 4", "16/12 08:12", "Chỉ số > 30 ngày", "Xem →"], ["Nguyễn Thu Hà", "Giảm mỡ", "Toàn thân × 3", "15/12 21:40", "—", "Xem →"], ["Võ Khang", "Sức bền", "Toàn thân × 2", "15/12 19:05", "Ghi chú chấn thương", "Xem →"]], { to: "TP-02" }),
  ] },
  { id: "TP-02", title: "Duyệt / chỉnh kế hoạch", uc: "PLAN-07", p: "w", menu: "tp", active: "Kế hoạch chờ duyệt", pageTitle: "Kế hoạch của Phạm An", back: "TP-01", body: [
    COLS([
      [CARD([TM("HỒ SƠ"), TB("Nam · 27 tuổi · Tăng cơ"), T("InBody 10/11: 70,2 kg · 18 % mỡ"), NOTE("Chỉ số đã hơn 30 ngày. Cân nhắc yêu cầu đo lại."), TM("Ghi chú: đau vai phải nhẹ")]), CARD([TM("AI ĐÃ KIỂM TRA"), CHECK("Thời lượng ≤ 60 phút", true), CHECK("Không trùng nhóm cơ 2 ngày liền", true)])],
      [TABS(["Ngày 1 · Trên", "Ngày 2 · Dưới", "Ngày 3 · Trên", "Ngày 4 · Dưới"], 0), TABLE(["Bài tập", "Hiệp × Lần", "Nghỉ", ""], [["Bench press", "4 × 8", "120 s", "Sửa · Đổi"], ["Overhead press", "3 × 10", "90 s", "Sửa · Đổi"], ["Lat pulldown", "3 × 12", "90 s", "Sửa · Đổi"], ["Face pull", "3 × 15", "60 s", "Sửa · Đổi"]]), INPUT("Nhận xét gửi học viên", "VD: Giảm tạ ép ngực tuần đầu vì vai phải còn đau"), ROW([BTN("Trả lại để chỉnh", "s"), BTN("Duyệt và gửi", "p", { to: "TP-01" })], { justify: "MAX" })],
    ], { ratio: [1, 2] }),
  ] },

  // ===== WEB ADMIN =====
  { id: "AD-01", title: "Dashboard", uc: "RPT-01, RPT-02", p: "w", menu: "ad", active: "Tổng quan", pageTitle: "Tổng quan hôm nay", body: [
    KPIS([["Lượt check-in hôm nay", "142", "+12 so với thứ Tư trước"], ["Đang trong phòng", "38", "Cao điểm 18:00–20:00"], ["Doanh thu tháng 12", "186 tr", "74 % mục tiêu"], ["Gói hết hạn trong 7 ngày", "21", "Xem danh sách →"]]),
    COLS([[CARD([H3("Lượt check-in theo giờ"), CHART(220, "Biểu đồ cột 6:00–22:00")])], [CARD([H3("Hội viên vắng ≥ 14 ngày"), NUM("27"), TM("Nguy cơ không gia hạn"), LIST([["Lê Văn Nam", "Vắng 21 ngày", ""], ["Đỗ Mai", "Vắng 15 ngày", ""]], { avatar: true }), BTN("Xem tất cả", "s", { to: "AD-02" })])]], { ratio: [2, 1] }),
    CARD([H3("Giao dịch gần đây"), TABLE(["Giờ", "Hội viên", "Nội dung", "Số tiền", "Kênh"], [["17:45", "Phạm An", "Gia hạn 3 tháng", "1.500.000đ", "Ví điện tử"], ["16:20", "Võ Khang", "Gói 1 tháng", "600.000đ", "Tại quầy"], ["14:05", "Lê Thảo", "3 tháng + 8 PT", "3.900.000đ", "Thẻ"]])]),
  ] },
  { id: "AD-02", title: "Danh sách hội viên", uc: "ADM-01", p: "w", menu: "ad", active: "Hội viên", pageTitle: "Hội viên", action: "+ Thêm hội viên", body: [
    ROW([INPUT("", "Tìm theo tên, SĐT…", "", { w: 360 }), CHIPS(["Tất cả", "Đang hoạt động", "Sắp hết hạn", "Vắng ≥ 7 ngày", "Bảo lưu"], [3])], { justify: "SPACE_BETWEEN" }),
    TABLE(["Hội viên", "Gói tập", "Trạng thái", "Hết hạn", "Lần tập gần nhất", ""], [["Nguyễn Thu Hà", "3 tháng", "Còn 5 ngày", "21/12/2026", "Hôm nay", "→"], ["Lê Văn Nam", "6 tháng", "Đang hoạt động", "02/04/2027", "21 ngày trước", "→"], ["Đỗ Mai", "1 tháng", "Đang hoạt động", "30/12/2026", "15 ngày trước", "→"], ["Trần Đức Huy", "12 tháng", "Bảo lưu", "—", "40 ngày trước", "→"], ["Phạm An", "3 tháng + PT", "Đang hoạt động", "10/02/2027", "Hôm qua", "→"]], { to: "AD-03" }),
    ROW([TM("Hiển thị 1–5 / 312"), TM("‹ 1 2 3 … 63 ›")], { justify: "SPACE_BETWEEN" }),
  ] },
  { id: "AD-03", title: "Chi tiết hội viên", uc: "ADM-01", p: "w", menu: "ad", active: "Hội viên", pageTitle: "Nguyễn Thu Hà", back: "AD-02", body: [
    COLS([[CARD([["avatar", 72, {}], H3("Nguyễn Thu Hà"), TM("0912 345 678 · Nữ · 24 tuổi"), BADGE("Còn 5 ngày"), BTN("Gia hạn tại quầy", "p", { to: "AD-05" }), BTN("Bảo lưu gói", "s")])],
      [TABS(["Gói & thanh toán", "Check-in", "Chỉ số cơ thể", "Kế hoạch"], 0), TABLE(["Gói", "Bắt đầu", "Kết thúc", "Thanh toán", "Trạng thái"], [["3 tháng", "21/09/2026", "21/12/2026", "1.500.000đ · Ví", "Còn 5 ngày"], ["1 tháng", "21/08/2026", "21/09/2026", "600.000đ · Tiền mặt", "Đã hết hạn"]])]], { ratio: [1, 3] }),
  ] },
  { id: "AD-04", title: "Check-in thời gian thực", uc: "CHK-05", p: "w", menu: "ad", active: "Check-in trực tiếp", pageTitle: "Check-in trực tiếp", body: [
    KPIS([["Đang trong phòng", "38", ""], ["Lượt hôm nay", "142", ""], ["Bị từ chối", "3", "Cần lễ tân hỗ trợ"]]),
    TABLE(["Giờ", "Hội viên", "Cách", "Kết quả", "Ghi chú", ""], [["18:04", "Lê Văn Nam", "Khuôn mặt", "Từ chối", "Gói hết hạn 01/12", "Gia hạn"], ["18:02", "Nguyễn Thu Hà", "Khuôn mặt", "Thành công", "Còn 5 ngày", ""], ["18:01", "Trần Minh", "QR", "Thành công", "", ""], ["17:58", "Khách", "—", "Không nhận diện", "Đã chuyển QR", ""]], { highlight: 0 }),
  ] },
  { id: "AD-05", title: "Thu tiền tại quầy", uc: "PAY-04", p: "w", menu: "ad", active: "Thu tiền tại quầy", pageTitle: "Thu tiền tại quầy", body: [
    COLS([[INPUT("Hội viên", "Nguyễn Thu Hà · 0912 345 678"), H3("Chọn gói"), RADIO([["Gói 1 tháng", "600.000đ"], ["Gói 3 tháng", "1.500.000đ"], ["Gói 6 tháng", "2.700.000đ"]], 1), INPUT("Mã khuyến mãi", "Không bắt buộc")],
      [CARD([H3("Tóm tắt"), ROW([T("Gói 3 tháng"), T("1.500.000đ")], { justify: "SPACE_BETWEEN" }), ROW([T("Giảm giá"), T("0đ")], { justify: "SPACE_BETWEEN" }), DIV(), ROW([TB("Tổng"), NUM("1.500.000đ")], { justify: "SPACE_BETWEEN" }), RADIO([["Tiền mặt", ""], ["Chuyển khoản", ""], ["Quẹt thẻ", ""]], 0), BTN("Xác nhận đã thu tiền", "p"), TM("In hoá đơn sau khi xác nhận")])]], { ratio: [3, 2] }),
  ] },
  { id: "AD-06", title: "Quản lý gói tập", uc: "PKG-07", p: "w", menu: "ad", active: "Gói tập", pageTitle: "Gói tập", action: "+ Tạo gói", body: [
    TABLE(["Tên gói", "Thời hạn", "Giá", "Kèm PT", "Đang bán", "Hội viên đang dùng", ""], [["Gói 1 tháng", "30 ngày", "600.000đ", "—", "Bật", "64", "Sửa"], ["Gói 3 tháng", "90 ngày", "1.500.000đ", "—", "Bật", "141", "Sửa"], ["Gói 3 tháng + 8 PT", "90 ngày", "3.900.000đ", "8 buổi", "Bật", "22", "Sửa"], ["Gói 12 tháng", "365 ngày", "5.400.000đ", "—", "Tắt", "85", "Sửa"]]),
  ] },
  { id: "AD-07", title: "Quản lý thiết bị", uc: "ADM-07", p: "w", menu: "ad", active: "Thiết bị", pageTitle: "Thiết bị", action: "+ Thêm thiết bị", body: [
    CHIPS(["Tất cả (46)", "Đang dùng", "Cần bảo trì (3)", "Hỏng (1)"], [2]),
    TABLE(["Thiết bị", "Khu vực", "Nhóm bài", "Bảo trì gần nhất", "Trạng thái", ""], [["Máy chạy bộ #3", "Cardio", "Sức bền", "02/09/2026", "Cần bảo trì", "Cập nhật"], ["Giàn squat #1", "Tạ tự do", "Thân dưới", "15/11/2026", "Đang dùng", "Cập nhật"], ["Máy kéo xô", "Máy", "Lưng", "10/10/2026", "Hỏng", "Cập nhật"]]),
    NOTE("Thiết bị “Hỏng” sẽ không được AI chọn khi tạo kế hoạch và đổi bài."),
  ] },
  { id: "AD-08", title: "Báo cáo doanh thu", uc: "RPT-01", p: "w", menu: "ad", active: "Báo cáo doanh thu", pageTitle: "Báo cáo doanh thu", action: "Xuất Excel", body: [
    ROW([CHIPS(["7 ngày", "Tháng này", "Quý này", "Tuỳ chọn"], [1])], {}),
    KPIS([["Doanh thu", "186.400.000đ", "+8 % so với tháng 11"], ["Gói mới", "48", ""], ["Gia hạn", "71", "Tỉ lệ gia hạn 62 %"], ["Hoàn tiền", "1.200.000đ", "2 giao dịch"]]),
    COLS([[CARD([H3("Doanh thu theo ngày"), CHART(220, "Biểu đồ đường")])], [CARD([H3("Theo loại gói"), CHART(220, "Biểu đồ cột ngang")])]], { ratio: [2, 1] }),
  ] },

  // ===== KIOSK =====
  { id: "KS-01", title: "Màn hình chờ", uc: "CHK-01", p: "k", body: [
    SP(120), H1("Chào mừng đến phòng tập", { align: "center" }), T("Đứng trước camera để check-in", { align: "center" }),
    CAM(760, "Vùng camera – đứng cách 60–80 cm"), SP(40), BTN("Quét mã QR", "s", { to: "KS-06" }), TM("Cần hỗ trợ? Gặp lễ tân bên phải", { align: "center" }),
  ] },
  { id: "KS-02", title: "Đang nhận diện", uc: "CHK-01", p: "k", body: [
    SP(120), H1("Giữ yên một chút…", { align: "center" }), CAM(760, "Khung khuôn mặt đã khoá", { scanning: true }),
    SPIN("Đang nhận diện"), TM("Phản hồi dưới 2 giây", { align: "center" }),
  ] },
  { id: "KS-03", title: "Chào mừng (thành công)", uc: "CHK-01, NFR-01", p: "k", key: true, body: [
    SP(420), ICON("check", "", { big: true, align: "center", m: 1 }), H1("Chào mừng, Thu Hà!", { align: "center", m: 2 }),
    T("Check-in lúc 18:02", { align: "center" }),
    CARD([ROW([TB("Gói 3 tháng"), TB("Còn 56 ngày")], { justify: "SPACE_BETWEEN" }), ROW([TM("Hôm nay: Ngày 2 · Thân dưới"), TM("~45 phút")], { justify: "SPACE_BETWEEN" })], { m: 3 }),
    SP(300), TM("Tự quay lại màn hình chờ sau 3 giây", { align: "center", m: 4 }), PROG(66, "", ""),
  ], notes: ["Biểu tượng kết quả lớn nhất màn hình, nhìn từ 1,5 m vẫn biết thành công hay không.", "Gọi tên – xác nhận đúng người, tạo cảm giác được chào đón.", "Thông tin phụ hữu ích ngay lúc vào phòng: gói còn bao lâu, buổi tập hôm nay.", "Không cần chạm; thanh đếm ngược cho người phía sau biết sắp đến lượt."] },
  { id: "KS-04", title: "Gói không hợp lệ", uc: "CHK-03", p: "k", body: [
    SP(420), ICON("alert-triangle", "", { big: true, align: "center" }), H1("Gói tập đã hết hạn", { align: "center" }),
    T("Gói của bạn hết hạn ngày 01/12/2026. Lễ tân sẽ hỗ trợ gia hạn ngay tại quầy.", { align: "center" }),
    SP(200), BTN("Gọi lễ tân", "p"), BTN("Xong", "s", { to: "KS-01" }), TM("Thông tin chi tiết chỉ hiển thị trong ứng dụng của bạn", { align: "center" }),
  ] },
  { id: "KS-05", title: "Không nhận diện được", uc: "CHK-01 (lỗi)", p: "k", body: [
    SP(420), ICON("face-scan", "", { big: true, align: "center" }), H1("Chưa nhận diện được", { align: "center" }),
    T("Hãy đứng thẳng, nhìn vào camera và bỏ khẩu trang/kính râm.", { align: "center" }),
    SP(200), BTN("Thử lại", "s", { to: "KS-02" }), BTN("Quét mã QR", "p", { to: "KS-06" }), TM("Hoặc gặp lễ tân để được hỗ trợ", { align: "center" }),
  ] },
  { id: "KS-06", title: "Quét mã QR", uc: "CHK-02", p: "k", body: [
    SP(160), H1("Đưa mã QR vào khung", { align: "center" }), T("Mở ứng dụng → Check-in → Mã QR", { align: "center" }),
    CAM(640, "Vùng quét mã", { qr: true }), SP(60), BTN("Quay lại nhận diện khuôn mặt", "s", { to: "KS-01" }),
  ] },
  { id: "KS-07", title: "Mất kết nối", uc: "CHK-01 (lỗi)", p: "k", body: [
    SP(520), ICON("info", "", { big: true, align: "center" }), H1("Kiosk tạm thời gián đoạn", { align: "center" }),
    T("Vui lòng check-in tại quầy lễ tân. Xin lỗi vì sự bất tiện.", { align: "center" }), TM("Đang tự kết nối lại…", { align: "center" }),
  ] },

  // ===== LANDING =====
  { id: "L-01", title: "Landing (desktop)", uc: "LAND-01 → 04", p: "lw", body: [
    ROW([["logo", 0, {}], ROW([TM("Gói tập"), TM("Huấn luyện viên"), TM("Ứng dụng"), TM("Liên hệ")], { gap: 32 }), BTN("Đăng ký tập thử", "p")], { justify: "SPACE_BETWEEN", pad: true }),
    COLS([[SP(60), H1("Phòng tập gần nhà, có kế hoạch riêng cho bạn"), T("Kế hoạch tập gợi ý theo mục tiêu, PT duyệt, check-in bằng khuôn mặt. Không cần biết gì về gym để bắt đầu."), ROW([BTN("Đăng ký tập thử miễn phí", "p"), BTN("Xem bảng giá", "s")])], [IMG(420, "Ảnh/video phòng tập thật")]], { ratio: [1, 1], pad: true }),
    ROW([CARD([ICON("sparkles"), TB("Kế hoạch theo mục tiêu"), TM("AI gợi ý, PT duyệt")], { grow: true }), CARD([ICON("face-scan"), TB("Check-in 2 giây"), TM("Không cần thẻ")], { grow: true }), CARD([ICON("body"), TB("Theo dõi tiến bộ"), TM("Chỉ số & ảnh tiến trình")], { grow: true })], { pad: true }),
    H2("Bảng giá", { align: "center" }),
    ROW([CARD([TB("1 tháng"), NUM("600.000đ"), BTN("Chọn", "s")], { grow: true }), CARD([TB("3 tháng"), BADGE("Phổ biến"), NUM("1.500.000đ"), BTN("Chọn", "p")], { grow: true, selected: true }), CARD([TB("3 tháng + 8 PT"), NUM("3.900.000đ"), BTN("Chọn", "s")], { grow: true })], { pad: true }),
    H2("Huấn luyện viên", { align: "center" }),
    ROW([CARD([IMG(160, "Ảnh PT"), TB("Lê Quang Minh"), TM("Giảm mỡ · Người mới")], { grow: true }), CARD([IMG(160, "Ảnh PT"), TB("Ngô Lan"), TM("Tăng cơ · Nữ")], { grow: true }), CARD([IMG(160, "Ảnh PT"), TB("Vũ Tùng"), TM("Phục hồi · Sức bền")], { grow: true })], { pad: true }),
    CARD([H2("Đăng ký tập thử 1 buổi"), ROW([INPUT("Họ tên", "", "", { grow: true }), INPUT("Số điện thoại", "", "", { grow: true }), INPUT("Khung giờ", "Tối 18–20h", "", { grow: true }), BTN("Gửi đăng ký", "p")], { align: "MAX" })], { pad: true }),
    ROW([TM("Địa chỉ phòng tập · Bản đồ"), TM("Mở cửa 5:30–22:00")], { justify: "SPACE_BETWEEN", pad: true }),
  ] },
  { id: "L-02", title: "Landing (mobile)", uc: "LAND-01 → 04", p: "lm", body: [
    ROW([["logo", 0, {}], ICON("settings")], { justify: "SPACE_BETWEEN" }),
    IMG(220, "Ảnh/video phòng tập"), H1("Phòng tập gần nhà, có kế hoạch riêng cho bạn"), BTN("Đăng ký tập thử miễn phí", "p"),
    CARD([TB("Kế hoạch theo mục tiêu"), TM("AI gợi ý, PT duyệt")]), CARD([TB("Check-in 2 giây"), TM("Không cần thẻ")]),
    H2("Bảng giá"), CARD([ROW([TB("3 tháng"), BADGE("Phổ biến")], { justify: "SPACE_BETWEEN" }), NUM("1.500.000đ")], { selected: true }), CARD([TB("1 tháng"), NUM("600.000đ")]),
    H2("Đăng ký tập thử"), INPUT("Họ tên", ""), INPUT("Số điện thoại", ""), BTN("Gửi đăng ký", "p"),
  ] },
];

// ---------------------------------------------------------------------
// WIREFLOW: các hàng màn hình theo User Flow (Bước 4); nhãn mũi tên = hành động người dùng
// ---------------------------------------------------------------------
const FLOWS = [
  { section: "Mobile – Hội viên", rows: [
    { title: "Onboarding", items: ["MB-01", "Tạo tài khoản", "MB-02", "Tiếp tục", "MB-03", "Xác nhận OTP", "MB-05"] },
    { title: "Đăng nhập (nhánh)", items: ["MB-04", "Đăng nhập", "MB-05"] },
    { title: "UF-1 · Tạo kế hoạch AI (UC-PLAN-03)", items: ["MB-06", "Tiếp tục", "MB-07", "Tạo kế hoạch", "MB-08", "Tự chuyển", "MB-09", "Áp dụng", "MB-09b", "Đồng ý", "MB-10"] },
    { title: "UF-4 · Buổi tập và đổi bài (UC-PLAN-08/09/10)", items: ["MB-11", "Chạm “Đổi bài”", "MB-13", "Mở bài", "MB-12", "Kết thúc buổi", "MB-14"] },
    { title: "UF-2 · Thanh toán và IPN (UC-PAY-01)", items: ["MB-18", "Chọn gói", "MB-19", "Đăng ký", "MB-20", "Thanh toán (cổng ngoài)", "MB-21", "IPN thành công", "MB-22"] },
    { title: "UF-2 · Nhánh lỗi", note: "↳ từ MB-21 khi cổng trả về huỷ/thất bại", items: ["MB-22b", "Thanh toán lại", "MB-20"] },
    { title: "Cơ thể (BODY) · UF-5 So sánh ảnh", items: ["MB-15", "Nút +", "MB-16", "Lưu → về", "MB-15", "Ảnh tiến trình", "MB-27"] },
    { title: "Check-in · Chuyên cần · Thông báo · Tài khoản", items: ["MB-23", "Đăng ký khuôn mặt", "MB-24", null, "MB-17", null, "MB-25", null, "MB-26"] },
  ] },
  { section: "Mobile – Huấn luyện viên", rows: [
    { title: "Hôm nay → học viên", items: ["TR-01", "Chạm học viên", "TR-03", null, "TR-02"] },
  ] },
  { section: "Web – Trainer Portal", rows: [
    { title: "UC-PLAN-07 · Duyệt kế hoạch", items: ["TP-01", "Mở kế hoạch", "TP-02"] },
  ] },
  { section: "Web – Admin / Lễ tân", rows: [
    { title: "Tổng quan → hội viên → thu tiền", items: ["AD-01", "Xem tất cả", "AD-02", "Chọn hội viên", "AD-03", "Gia hạn tại quầy", "AD-05"] },
    { title: "Vận hành & danh mục", items: ["AD-04", null, "AD-06", null, "AD-07", null, "AD-08"] },
  ] },
  { section: "Kiosk", rows: [
    { title: "UF-3 · Check-in khuôn mặt (UC-CHK-01) – luồng chính", items: ["KS-01", "Đứng vào camera", "KS-02", "Khớp + gói hợp lệ (< 2 s)", "KS-03"] },
    { title: "UF-3 · Nhánh lỗi", note: "↳ các kết quả khác từ KS-02", items: ["KS-04", null, "KS-05", "Quét mã QR", "KS-06", null, "KS-07"] },
  ] },
  { section: "Web Landing", rows: [
    { title: "Khách (Guest)", items: ["L-01", null, "L-02"] },
  ] },
];
const KEY_SCREENS = ["MB-09", "MB-11", "MB-13", "KS-03", "MB-27"];
const MENUS = {
  ad: ["Tổng quan", "Check-in trực tiếp", "Thu tiền tại quầy", "Hội viên", "Huấn luyện viên", "Gói tập", "Thiết bị", "Báo cáo doanh thu", "Cài đặt"],
  tp: ["Hôm nay", "Kế hoạch chờ duyệt", "Học viên", "Lịch hẹn", "Tin nhắn", "Tài khoản"]
};
const MENU_ICONS = { "Tổng quan": "dashboard", "Check-in trực tiếp": "qr-scan", "Thu tiền tại quầy": "credit-card", "Hội viên": "users", "Huấn luyện viên": "user", "Gói tập": "credit-card", "Thiết bị": "dumbbell", "Báo cáo doanh thu": "bar-chart", "Cài đặt": "settings", "Hôm nay": "dashboard", "Kế hoạch chờ duyệt": "sparkles", "Học viên": "users", "Lịch hẹn": "calendar", "Tin nhắn": "message", "Tài khoản": "user" };
const MENU_LINKS = { "Tổng quan": "AD-01", "Check-in trực tiếp": "AD-04", "Thu tiền tại quầy": "AD-05", "Hội viên": "AD-02", "Gói tập": "AD-06", "Thiết bị": "AD-07", "Báo cáo doanh thu": "AD-08", "Kế hoạch chờ duyệt": "TP-01" };
const NAV_M = [["Home", "home", "Trang chủ", "MB-05"], ["Schedule", "calendar", "Lịch tập", "MB-10"], ["CheckIn", "qr-scan", "Check-in", "MB-23"], ["Body", "body", "Cơ thể", "MB-15"], ["Account", "user", "Tài khoản", "MB-26"]];
const NAV_T = [["Today", "dashboard", "Hôm nay", "TR-01"], ["Clients", "users", "Học viên", "TR-02"], ["Appts", "calendar", "Lịch hẹn", null], ["Msg", "message", "Tin nhắn", null]];


// =====================================================================
// SPEC HI-FI – Bước 8 – bổ sung lên spec wireframe (spec.js phải nạp trước)
// =====================================================================
const BRAND = "SBL Fitness"; // tên làm việc – đổi tại đây nếu nhóm chốt tên khác
const HSCREENS = JSON.parse(JSON.stringify(SCREENS));
const HS = {}; for (const s of HSCREENS) HS[s.id] = s;
const findBlock = (blocks, pred) => { for (const b of blocks) { if (pred(b)) return b; if (Array.isArray(b[1]) && Array.isArray(b[1][0])) { const r = findBlock(b[1], pred); if (r) return r; } } return null; };
const optOf = (b) => b[b.length - 1];

// --- 1. Chỉnh màn có sẵn cho prototype kiểm thử ---
// MB-11: bài 3 chưa đổi (để nhiệm vụ đổi bài ở Bước 9 bắt đầu từ trạng thái sạch)
{ const b = findBlock(HS["MB-11"].body, (x) => x[0] === "ex" && x[1] === "Bulgarian split squat"); b[3] = "todo"; b[4] = {}; }
// MB-13: xác nhận → MB-11s (đã đổi)
optOf(findBlock(HS["MB-13"].overlay.blocks, (x) => x[0] === "btn")).to = "MB-11s";
// MB-16: lưu → MB-15s (có toast)
optOf(findBlock(HS["MB-16"].body, (x) => x[0] === "btn" && x[1] === "Lưu chỉ số")).to = "MB-15s";
// MB-09: "Tạo lại" quay về MB-07
optOf(findBlock(HS["MB-09"].body, (x) => x[0] === "btn" && x[1] === "Tạo lại")).to = "MB-07";
// MB-09b: “Nhờ PT xem trước” → MB-09p
optOf(findBlock(HS["MB-09b"].overlay.blocks, (x) => x[0] === "btn" && x[1] === "Nhờ PT xem trước")).to = "MB-09p";
// Kiosk + màn chờ: chuyển cảnh tự động
HS["KS-01"].body.forEach((b) => { if (b[0] === "cam") optOf(b).to = "KS-02"; });
HS["KS-02"].auto = { to: "KS-03", t: 1.5 };
HS["KS-03"].auto = { to: "KS-01", t: 3 };
HS["MB-08"].auto = { to: "MB-09", t: 2.5 };
HS["MB-21"].auto = { to: "MB-22", t: 2.5 };
HS["KS-04"].body.forEach((b) => { if (b[0] === "btn" && b[1] === "Gọi lễ tân") optOf(b).to = "KS-01"; });
// Landing: nút đăng ký cuộn tới form (prototype: sang bản mobile để minh hoạ) – giữ nguyên
// Nhãn badge cho màn hi-fi
// AD-02 lọc "Vắng ≥ 7 ngày" → dòng đầu là hội viên vắng
{ const t = findBlock(HS["AD-02"].body, (x) => x[0] === "table"); t[2] = [["Lê Văn Nam", "6 tháng", "Đang hoạt động", "02/04/2027", "21 ngày trước", "→"], ["Đỗ Mai", "1 tháng", "Còn 14 ngày", "30/12/2026", "15 ngày trước", "→"], ["Trần Đức Huy", "12 tháng", "Bảo lưu", "—", "40 ngày trước", "→"], ["Võ Khang", "3 tháng", "Còn 5 ngày", "21/12/2026", "9 ngày trước", "→"], ["Ngô Bình", "1 tháng", "Đã hết hạn", "01/12/2026", "18 ngày trước", "→"]]; }

// AD-03 / AD-05: hội viên mục tiêu của nhiệm vụ T5 là Ngô Bình (vắng 18 ngày, gói đã hết hạn)
for (const id of ["AD-03", "AD-05"]) {
  let j = JSON.stringify(HS[id]);
  j = j.split("Nguyễn Thu Hà · 0912 345 678").join("Ngô Bình · 0987 654 321").split("Nguyễn Thu Hà").join("Ngô Bình").split("0912 345 678 · Nữ · 24 tuổi").join("0987 654 321 · Nam · 31 tuổi")
    .split('["3 tháng","21/09/2026","21/12/2026","1.500.000đ · Ví","Còn 5 ngày"]').join('["1 tháng","01/11/2026","01/12/2026","600.000đ · Tiền mặt","Đã hết hạn"]')
    .split('["1 tháng","21/08/2026","21/09/2026","600.000đ · Tiền mặt","Đã hết hạn"]').join('["1 tháng","01/10/2026","01/11/2026","600.000đ · Tiền mặt","Đã hết hạn"]')
    .split('"Còn 5 ngày"').join('"Đã hết hạn"');
  const o = JSON.parse(j); Object.assign(HS[id], o);
}
{ const t = findBlock(HS["AD-02"].body, (x) => x[0] === "table"); const r = t[2].pop(); t[2].unshift(r); optOf(t).to = "AD-03"; }

// Nhãn biểu đồ: bỏ chú thích kiểu wireframe, thêm loại biểu đồ
{ const CH = { "Biểu đồ cân nặng & % mỡ (2 đường)": ["12 tuần gần nhất", "body"], "Biểu đồ tiến độ": ["8 tuần gần nhất", "body"], "Biểu đồ cột 6:00–22:00": ["Hôm nay, 6:00–22:00", "bar"], "Biểu đồ đường": ["Tháng 12/2026 · triệu đồng", "line"], "Biểu đồ cột ngang": ["Số gói bán theo loại", "bar"] };
  const walk = (bl) => { for (const b of bl) { if (!Array.isArray(b)) continue; if (b[0] === "chart" && CH[b[2]]) { const c = CH[b[2]]; b[2] = c[0]; optOf(b).kind = c[1]; } for (const x of b) if (Array.isArray(x)) walk(x); } };
  for (const sc of HSCREENS) walk(sc.body); }

// --- 2. Màn trạng thái bổ sung ---
const STATE = (type, title, desc, btn, o) => ["state", type, title, desc, btn || "", o || {}];
const TOAST = (type, text) => ({ type: "toast", kind: type, text: text });
const EXTRA = [
  { id: "MB-11s", title: "Buổi tập – sau khi đổi bài", uc: "PLAN-10", p: "m", appbar: { title: "Ngày 2 · Thân dưới", back: "MB-05", action: "info" }, body: [
    CARD([ROW([COL([TM("TIẾN ĐỘ"), NUM("1/5 bài")]), COL([TM("THỜI GIAN"), NUM("13:05")]), COL([TM("ƯỚC TÍNH"), NUM("45′")])], { justify: "SPACE_BETWEEN" }), PROG(20, "", "")]),
    ["ex", "Squat với tạ đòn", "4 hiệp × 8–10 lần · Nghỉ 90 giây", "done", {}],
    ["ex", "Hip hinge với tạ đơn", "3 hiệp × 10 lần · Nghỉ 90 giây", "swapped", { from: "Romanian deadlift", to: "MB-12" }],
    ["ex", "Bulgarian split squat", "3 hiệp × 10 lần mỗi chân", "todo", {}],
    ["ex", "Hip thrust", "3 hiệp × 12 lần · Nghỉ 60 giây", "todo", {}],
    BTN("Tiếp tục bài 2", "p", { to: "MB-12" }),
  ], overlay: TOAST("Success", "Đã đổi sang Hip hinge với tạ đơn. Số hiệp giữ nguyên."), state: true },
  { id: "MB-11L", title: "Buổi có PT – khoá đổi bài", uc: "PLAN-10 (ràng buộc)", p: "m", appbar: { title: "Ngày 2 · Thân dưới", back: "MB-05", action: "info" }, body: [
    NOTE("Buổi này có PT Minh hướng dẫn nên không đổi bài trong ứng dụng. Nếu máy bận, hãy báo PT để được gợi ý bài khác."),
    ["ex", "Squat với tạ đòn", "4 hiệp × 8–10 lần · Nghỉ 90 giây", "done", {}],
    ["ex", "Romanian deadlift", "3 hiệp × 10 lần · Nghỉ 90 giây", "locked", {}],
    ["ex", "Bulgarian split squat", "3 hiệp × 10 lần mỗi chân", "todo", {}],
    BTN("Tiếp tục bài 2", "p", { to: "MB-12" }),
  ], state: true },
  { id: "MB-09p", title: "Kế hoạch chờ PT duyệt", uc: "PLAN-03, PLAN-07", p: "m", appbar: { title: "Kế hoạch của bạn", back: "MB-09" }, body: [
    CARD([ROW([TM("KẾ HOẠCH 4 TUẦN · GIẢM MỠ"), BADGE("Chờ PT duyệt")], { justify: "SPACE_BETWEEN" }), H2("Toàn thân × 3 buổi/tuần"), TM("Đã gửi cho PT Minh lúc 21:40")]),
    NOTE("PT thường phản hồi trong vòng 24 giờ. Trong lúc chờ, bạn vẫn có thể tập buổi đầu tiên – các buổi sau sẽ cập nhật theo góp ý của PT."),
    LIST([["T2 · Ngày 1 · Toàn thân A", "5 bài · 44 phút · Có thể tập ngay", "chevron-right"], ["T4 · Ngày 2 · Toàn thân B", "Chờ PT duyệt", "lock"], ["T6 · Ngày 3 · Toàn thân C", "Chờ PT duyệt", "lock"]]),
    BTN("Bắt đầu buổi 1", "p", { to: "MB-11" }), BTN("Nhắn cho PT", "s"),
  ], state: true },
  { id: "MB-10e", title: "Lịch tập – chưa có kế hoạch", uc: "PLAN-08 (trống)", p: "m", nav: "Schedule", appbar: { title: "Lịch tập", root: true }, body: [
    SP(60), STATE("Empty", "Chưa có kế hoạch tập", "Tạo kế hoạch đầu tiên chỉ mất khoảng 2 phút. AI gợi ý dựa trên mục tiêu của bạn.", "Tạo kế hoạch", { to: "MB-06" }),
  ], state: true },
  { id: "MB-15e", title: "Cơ thể – chưa có lần đo", uc: "BODY-06 (trống)", p: "m", nav: "Body", appbar: { title: "Cơ thể", root: true }, body: [
    SP(60), STATE("Empty", "Chưa có chỉ số nào", "Nhập cân nặng hôm nay hoặc đặt lịch đo InBody tại phòng để bắt đầu theo dõi tiến bộ.", "Nhập chỉ số", { to: "MB-16" }),
  ], state: true },
  { id: "MB-15s", title: "Cơ thể – sau khi lưu chỉ số", uc: "BODY-02", p: "m", nav: "Body", appbar: { title: "Cơ thể", root: true, action: "plus", actionTo: "MB-16" }, body: JSON.parse(JSON.stringify(HS["MB-15"].body)), overlay: TOAST("Success", "Đã lưu chỉ số ngày 16/12."), state: true },
  { id: "MB-18x", title: "Gói tập – lỗi tải", uc: "PKG-01 (lỗi)", p: "m", appbar: { title: "Gói tập", back: "MB-05" }, body: [
    SP(60), STATE("Error", "Chưa tải được danh sách gói", "Có thể do kết nối mạng chập chờn. Kiểm tra mạng rồi thử lại nhé.", "Thử lại", { to: "MB-18" }),
  ], state: true },
  { id: "MB-08x", title: "Tạo kế hoạch – chưa đạt thời lượng", uc: "PLAN-03 (ngoại lệ)", p: "m", appbar: { title: "Kế hoạch của bạn", back: "MB-06" }, body: [
    SP(40), STATE("Error", "Chưa tạo được kế hoạch vừa 45 phút", "Với mục tiêu và số bài cần thiết, mỗi buổi cần khoảng 55 phút. Bạn có thể tăng thời lượng hoặc giảm số buổi trong tuần.", "Chọn 60 phút/buổi", { to: "MB-08" }),
    BTN("Sửa hồ sơ tập luyện", "g", { to: "MB-06" }),
  ], state: true },
  { id: "TP-01e", title: "Chờ duyệt – đã xử lý hết", uc: "PLAN-07 (trống)", p: "w", menu: "tp", active: "Kế hoạch chờ duyệt", pageTitle: "Kế hoạch chờ duyệt", body: [
    CHIPS(["Chờ duyệt (0)", "Đã duyệt", "Đã trả lại"], [0]), SP(40),
    STATE("Empty", "Không còn kế hoạch nào chờ duyệt", "Bạn đã xử lý hết. Kế hoạch mới sẽ hiện ở đây và bạn sẽ nhận thông báo.", "Xem học viên", {}),
  ], state: true },
];
for (const e of EXTRA) { HSCREENS.push(e); HS[e.id] = e; }

// --- 3. Bố cục trang hi-fi và nhiệm vụ prototype ---
const HROWS = [
  { section: "Mobile – Hội viên", rows: [
    { title: "Onboarding", items: ["MB-01", "MB-02", "MB-03", "MB-04", "MB-05"] },
    { title: "T1 · Tạo kế hoạch AI (UC-PLAN-03)", items: ["MB-06", "MB-07", "MB-08", "MB-09", "MB-09b", "MB-09p", "MB-10"] },
    { title: "T2 · Buổi tập và đổi bài (UC-PLAN-08/09/10)", items: ["MB-11", "MB-13", "MB-11s", "MB-12", "MB-14"] },
    { title: "T3 · Gia hạn gói và thanh toán (UC-PAY-01)", items: ["MB-18", "MB-19", "MB-20", "MB-21", "MB-22", "MB-22b"] },
    { title: "T4 · Chỉ số cơ thể và ảnh tiến trình (UC-BODY)", items: ["MB-15", "MB-16", "MB-15s", "MB-27", "MB-17"] },
    { title: "Check-in · Thông báo · Tài khoản", items: ["MB-23", "MB-24", "MB-25", "MB-26"] },
    { title: "Trạng thái rỗng · lỗi · ràng buộc", items: ["MB-10e", "MB-15e", "MB-18x", "MB-08x", "MB-11L"] },
  ] },
  { section: "Mobile – Huấn luyện viên", rows: [{ title: "Hôm nay · Học viên", items: ["TR-01", "TR-02", "TR-03"] }] },
  { section: "Web – Trainer Portal", rows: [{ title: "Duyệt kế hoạch (UC-PLAN-07)", items: ["TP-01", "TP-02", "TP-01e"] }] },
  { section: "Web – Admin / Lễ tân", rows: [
    { title: "T5 · Tìm hội viên vắng mặt và gia hạn tại quầy", items: ["AD-01", "AD-02", "AD-03", "AD-05"] },
    { title: "Vận hành và danh mục", items: ["AD-04", "AD-06", "AD-07", "AD-08"] },
  ] },
  { section: "Kiosk", rows: [{ title: "Check-in khuôn mặt / QR (UC-CHK-01, 02)", items: ["KS-01", "KS-02", "KS-03", "KS-04", "KS-05", "KS-06", "KS-07"] }] },
  { section: "Web Landing", rows: [{ title: "Khách (Guest)", items: ["L-01", "L-02"] }] },
];
const TASKS = [
  ["T1", "Tạo kế hoạch tập cho mục tiêu giảm mỡ, 3 buổi/tuần, mỗi buổi 45 phút", "MB-05", "MB-10", "MB-05 → 06 → 07 → 08 (tự chuyển) → 09 → 09b → 10"],
  ["T2", "Đang tập, khu tạ đòn bận – đổi bài Romanian deadlift", "MB-11", "MB-11s", "MB-11 → 13 → 11s"],
  ["T3", "Gia hạn gói 3 tháng, dùng mã NAMMOI", "MB-05", "MB-22", "MB-05 → 18 → 19 → 20 → 21 (tự chuyển) → 22"],
  ["T4", "Nhập cân nặng hôm nay và xem biểu đồ tiến độ", "MB-05", "MB-15s", "MB-05 → (tab Cơ thể) 15 → 16 → 15s"],
  ["T5", "(Lễ tân) Tìm hội viên vắng ≥ 7 ngày có gói đã hết hạn và gia hạn tại quầy", "AD-01", "AD-05", "AD-01 → 02 → 03 → 05"],
];
const START_EXTRA = [["Kiosk check-in", "KS-01"], ["Trainer Portal", "TP-01"], ["Onboarding", "MB-01"]];

// =====================================================================
// SPEC HỆ THỐNG ĐẦY ĐỦ – bổ sung sau Bước 9 (nạp sau spec.js, spec_hifi.js)
// Phủ các Use Case còn thiếu ngoài MVP (R2 Should + R3 Could) và sửa liên kết cụt.
// =====================================================================
const MSG = (text, side, time, o) => ["msg", text, side, time || "", o || {}];
const linkTo = (id, pred, to) => { const b = findBlock(HS[id].body, pred); if (b) optOf(b).to = to; };

// ---------- 1. Điều hướng Web: menu đầy đủ ----------
MENUS.ad = ["Tổng quan", "Check-in trực tiếp", "Thu tiền tại quầy", "Giao dịch", "Hội viên", "Yêu cầu", "Huấn luyện viên", "Gói tập", "Nhập dữ liệu InBody", "Bài tập", "Thiết bị", "Mục tiêu & lịch tập", "Thông báo", "Báo cáo doanh thu", "Báo cáo vận hành", "Trang giới thiệu", "Cài đặt"];
MENUS.tp = ["Kế hoạch chờ duyệt", "Học viên", "Lịch hẹn", "Thư viện bài tập", "Tin nhắn"];
Object.assign(MENU_ICONS, { "Giao dịch": "swap", "Yêu cầu": "clock", "Nhập dữ liệu InBody": "body", "Bài tập": "image", "Thiết bị": "dumbbell", "Mục tiêu & lịch tập": "calendar", "Thông báo": "bell", "Báo cáo vận hành": "trending-up", "Trang giới thiệu": "home", "Thư viện bài tập": "image", "Lịch hẹn": "calendar", "Tin nhắn": "message", "Học viên": "users" });
Object.assign(MENU_LINKS, { "Giao dịch": "AD-12", "Yêu cầu": "AD-13", "Huấn luyện viên": "AD-11", "Nhập dữ liệu InBody": "AD-09", "Bài tập": "AD-16", "Mục tiêu & lịch tập": "AD-17", "Thông báo": "AD-19", "Báo cáo vận hành": "AD-21", "Trang giới thiệu": "AD-22", "Cài đặt": "AD-23", "Học viên": "TP-03", "Lịch hẹn": "TP-05", "Thư viện bài tập": "TP-06", "Tin nhắn": "TP-07" });
NAV_T[2][3] = "TR-04"; NAV_T[3][3] = "TR-06";

// ---------- 2. Sửa liên kết cụt trên màn có sẵn ----------
linkTo("MB-04", (x) => x[0] === "tm" && /Quên mật khẩu/.test(x[1]), "MB-04f");
HS["MB-26"].body = [
  ROW([["avatar", 56, {}], COL([H2("Nguyễn Thu Hà"), TM("0912 345 678 · PT: Lê Quang Minh")], { grow: true })]),
  CARD([ROW([TB("Gói 3 tháng + 8 PT"), BADGE("Đang hoạt động")], { justify: "SPACE_BETWEEN" }), TM("Hết hạn 21/03/2027 · Còn 6 buổi PT"), ROW([BTN("Gia hạn", "s", { grow: true, to: "MB-18" }), BTN("Bảo lưu", "g", { grow: true, to: "MB-33" })])]),
  LIST([["Lịch hẹn PT", "", "chevron-right", { to: "MB-29" }], ["Tin nhắn với PT Minh", "", "chevron-right", { to: "MB-30" }], ["Thư viện bài tập", "", "chevron-right", { to: "MB-39" }], ["Lịch sử thanh toán", "", "chevron-right", { to: "MB-34" }], ["Lịch sử check-in", "", "chevron-right", { to: "MB-35" }], ["Bảo mật & quyền riêng tư", "", "chevron-right", { to: "MB-26s" }], ["Đăng xuất", "", "log-out", { to: "MB-01" }]]),
];
HS["MB-26"].uc = "AUTH-03, AUTH-05, PKG-04";
HS["MB-10"].body.push(CARD([ROW([ICON("sparkles"), COL([TB("Kế hoạch của tôi"), TM("Toàn thân × 3 · Tuần 2/8 · Dinh dưỡng")], { grow: true }), ICON("chevron-right")])], { to: "MB-38" }));
linkTo("MB-22", (x) => x[0] === "btn" && x[1] === "Xem hoá đơn", "MB-34");
{ const c = findBlock(HS["MB-16"].body, (x) => x[0] === "chips"); c[1] = ["Tự nhập", "Từ ảnh phiếu InBody"]; optOf(c).to = "MB-16c"; }
HS["MB-16"].body.splice(HS["MB-16"].body.length - 2, 0, ROW([TM("Không biết % mỡ?", { grow: true }), TB("Ước lượng bằng hình →", { to: "MB-16b" })]));
linkTo("MB-09p", (x) => x[0] === "btn" && x[1] === "Nhắn cho PT", "MB-30");
linkTo("TR-01", (x) => x[0] === "btn" && x[1] === "Chỉnh kế hoạch", "TP-04");
{ const r = findBlock(HS["TR-01"].body, (x) => x[0] === "row"); optOf(r[1][0]).to = "TR-04"; }
HS["TR-03"].appbar.actionTo = "TR-08";
{ const l = findBlock(HS["TR-03"].body, (x) => x[0] === "list"); l[1].push(["Ảnh tiến trình được chia sẻ", "2 ảnh · 14/12/2026", "chevron-right", { to: "TR-07" }]); }
linkTo("TR-03", (x) => x[0] === "btn" && x[1] === "Chỉnh kế hoạch", "TP-04");
HS["TR-02"].body.push(BTN("Nhắn hỏi thăm Lê Văn Nam", "s", { to: "TR-08" }));
linkTo("AD-03", (x) => x[0] === "btn" && x[1] === "Bảo lưu gói", "AD-13");
HS["AD-04"].action = "Check-in thủ công"; HS["AD-04"].actionTo = "AD-04m";
HS["AD-06"].body.unshift(TABS(["Gói tập", "Khuyến mãi"], 0, { to: "AD-15" }));
HS["AD-08"].body.unshift(TABS(["Doanh thu", "Vận hành"], 0, { to: "AD-21" }));
linkTo("TP-01e", (x) => x[0] === "state", "TP-03");

// ---------- 3. Màn hình bổ sung ----------
const FULL = [
  // ===== Mobile hội viên: tài khoản & bảo mật =====
  { id: "MB-04f", title: "Quên mật khẩu", uc: "AUTH-04", p: "m", appbar: { title: "Quên mật khẩu", back: "MB-04" }, body: [
    T("Nhập số điện thoại đã đăng ký. Chúng tôi sẽ gửi mã xác thực 6 số để bạn đặt mật khẩu mới."),
    INPUT("Số điện thoại", "0912 345 678"), SP(300), BTN("Gửi mã", "p", { to: "MB-04r" }), TM("Không còn dùng số này? Gặp lễ tân để được hỗ trợ.", { align: "center" }),
  ] },
  { id: "MB-04r", title: "Đặt lại mật khẩu", uc: "AUTH-04, AUTH-09", p: "m", appbar: { title: "Đặt lại mật khẩu", back: "MB-04f" }, body: [
    T("Nhập mã 6 số đã gửi tới 0912 *** 678"), ROW([["otp", 6, {}]], { justify: "CENTER" }), TM("Gửi lại mã sau 00:52", { align: "center" }),
    INPUT("Mật khẩu mới", "Tối thiểu 8 ký tự, có chữ và số"), INPUT("Nhập lại mật khẩu mới", "••••••••"),
    SP(60), BTN("Đặt lại mật khẩu", "p", { to: "MB-04s" }),
  ] },
  { id: "MB-04s", title: "Đăng nhập – sau khi đặt lại mật khẩu", uc: "AUTH-04", p: "m", appbar: { title: "Đăng nhập", back: "MB-01" }, body: JSON.parse(JSON.stringify(HS["MB-04"].body)), overlay: { type: "toast", kind: "Success", text: "Đã đặt lại mật khẩu. Đăng nhập bằng mật khẩu mới nhé." }, state: true },
  { id: "MB-26s", title: "Bảo mật & quyền riêng tư", uc: "AUTH-06, AUTH-08, BODY-08", p: "m", appbar: { title: "Bảo mật & quyền riêng tư", back: "MB-26" }, body: [
    LIST([["Đổi mật khẩu", "", "chevron-right", { to: "MB-26p" }], ["Dữ liệu khuôn mặt", "Đã đăng ký 02/10/2026", "chevron-right", { to: "MB-24d" }], ["Ảnh tiến trình", "Riêng tư · chỉ chia sẻ khi bạn chọn", "chevron-right", { to: "MB-27" }]]),
    H3("Nhận thông báo"),
    LIST([["Nhắc lịch tập", "Trước buổi tập 2 giờ", "check"], ["Nhắc gia hạn gói", "Khi còn 7 ngày", "check"], ["Tin khuyến mãi", "Đang tắt", ""]]),
    NOTE("Chủ phòng tập không xem được ảnh tiến trình của bạn. PT chỉ xem những ảnh bạn chủ động chia sẻ."),
  ] },
  { id: "MB-26p", title: "Đổi mật khẩu", uc: "AUTH-06", p: "m", appbar: { title: "Đổi mật khẩu", back: "MB-26s" }, body: [
    INPUT("Mật khẩu hiện tại", "••••••••"), INPUT("Mật khẩu mới", "Tối thiểu 8 ký tự, có chữ và số"), INPUT("Nhập lại mật khẩu mới", "••••••••"),
    TM("Sau khi đổi, các thiết bị khác sẽ phải đăng nhập lại."), SP(160), BTN("Lưu mật khẩu mới", "p", { to: "MB-26s" }),
  ] },
  { id: "MB-24d", title: "Dữ liệu khuôn mặt", uc: "AUTH-07, AUTH-08", p: "m", appbar: { title: "Dữ liệu khuôn mặt", back: "MB-26s" }, body: [
    CARD([ROW([ICON("face-scan"), COL([TB("Đã đăng ký khuôn mặt"), TM("02/10/2026 · dùng để check-in tại Kiosk")], { grow: true }), BADGE("Đang hoạt động")])]),
    T("Hệ thống chỉ lưu đặc trưng khuôn mặt đã mã hoá, không lưu ảnh gốc. Nếu xoá, bạn vẫn check-in được bằng mã QR."),
    SP(180), BTN("Chụp lại khuôn mặt", "s", { to: "MB-24" }), BTN("Xoá dữ liệu khuôn mặt", "g", { to: "MB-24x" }),
  ] },
  { id: "MB-24x", title: "Xoá dữ liệu khuôn mặt – xác nhận", uc: "AUTH-08", p: "m", appbar: { title: "Dữ liệu khuôn mặt" }, body: [["lines", 6, {}]], overlay: { type: "modal", blocks: [
    ICON("alert-triangle"), H2("Xoá dữ liệu khuôn mặt?"),
    T("Bạn sẽ không check-in bằng khuôn mặt được nữa cho tới khi đăng ký lại. Mã QR vẫn dùng bình thường. Không thể hoàn tác."),
    BTN("Xoá dữ liệu", "d", { to: "MB-26s" }), BTN("Giữ lại", "g", { to: "MB-24d" }),
  ] }, state: true },
  // ===== Gói, thanh toán, check-in =====
  { id: "MB-33", title: "Yêu cầu bảo lưu gói", uc: "PKG-05", p: "m", priority: "C", appbar: { title: "Bảo lưu gói tập", back: "MB-26" }, body: [
    CARD([ROW([TB("Gói 3 tháng + 8 PT"), BADGE("Đang hoạt động")], { justify: "SPACE_BETWEEN" }), TM("Hết hạn 21/03/2027 · Được bảo lưu tối đa 15 ngày")]),
    H3("Bạn muốn tạm dừng bao lâu?"), CHIPS(["7 ngày", "10 ngày", "15 ngày"], [0]),
    INPUT("Bắt đầu từ", "21/12/2026"), INPUT("Lý do", "VD: đi công tác, ốm, về quê…"),
    NOTE("Trong thời gian bảo lưu bạn không check-in được. Ngày hết hạn sẽ lùi tương ứng: 28/03/2027."),
    BTN("Gửi yêu cầu", "p", { to: "MB-33s" }),
  ] },
  { id: "MB-33s", title: "Bảo lưu – đã gửi", uc: "PKG-05", p: "m", status: true, body: [
    SP(120), ICON("clock", "", { big: true, align: "center" }), H1("Đã gửi yêu cầu bảo lưu", { align: "center" }),
    T("Lễ tân sẽ xác nhận trong ngày làm việc. Bạn sẽ nhận thông báo khi yêu cầu được duyệt.", { align: "center" }),
    CARD([ROW([TM("Thời gian"), TB("21/12 → 27/12/2026")], { justify: "SPACE_BETWEEN" }), ROW([TM("Hết hạn mới (dự kiến)"), TB("28/03/2027")], { justify: "SPACE_BETWEEN" })]),
    SP(120), BTN("Về Tài khoản", "p", { to: "MB-26" }),
  ] },
  { id: "MB-34", title: "Lịch sử thanh toán & hoá đơn", uc: "PAY-03, PKG-04", p: "m", appbar: { title: "Lịch sử thanh toán", back: "MB-26" }, body: [
    LIST([["Gia hạn gói 3 tháng", "16/12/2026 · Ví điện tử · 1.350.000đ", "chevron-right", { to: "MB-34d" }], ["Gói 3 tháng + 8 PT", "21/09/2026 · Thẻ · 3.900.000đ", "chevron-right"], ["Gói 1 tháng", "21/08/2026 · Tiền mặt · 600.000đ", "chevron-right"]]),
    TM("Hoá đơn điện tử được gửi kèm email sau mỗi giao dịch."),
  ] },
  { id: "MB-34d", title: "Chi tiết hoá đơn", uc: "PAY-03", p: "m", appbar: { title: "Hoá đơn", back: "MB-34" }, body: [
    CARD([ROW([TB("SBL Fitness"), BADGE("Đã thanh toán")], { justify: "SPACE_BETWEEN" }), TM("Mã giao dịch GD-20261216-0148 · 16/12/2026 14:18"), DIV(),
      ROW([T("Gia hạn gói 3 tháng"), T("1.500.000đ")], { justify: "SPACE_BETWEEN" }), ROW([T("Mã NAMMOI"), T("−150.000đ")], { justify: "SPACE_BETWEEN" }), DIV(),
      ROW([TB("Tổng"), NUM("1.350.000đ")], { justify: "SPACE_BETWEEN" }), TM("Ví điện tử · Hiệu lực 21/12/2026 → 21/03/2027")]),
    SP(100), BTN("Tải hoá đơn PDF", "s"), BTN("Về danh sách", "g", { to: "MB-34" }),
  ] },
  { id: "MB-35", title: "Lịch sử check-in", uc: "CHK-04", p: "m", appbar: { title: "Lịch sử check-in", back: "MB-26" }, body: [
    ROW([CARD([TM("THÁNG 12"), NUM("7 lần")], { grow: true }), CARD([TM("TB MỖI TUẦN"), NUM("2,3")], { grow: true })]),
    CHIPS(["Tháng này", "Tháng trước", "3 tháng"], [0]),
    LIST([["Thứ Tư, 16/12", "18:02 · Khuôn mặt · Kiosk", ""], ["Thứ Hai, 14/12", "17:48 · Khuôn mặt · Kiosk", ""], ["Thứ Bảy, 12/12", "08:15 · Mã QR", ""], ["Thứ Năm, 10/12", "18:20 · Lễ tân hỗ trợ", ""]]),
  ] },
  // ===== Cơ thể =====
  { id: "MB-16b", title: "Ước lượng % mỡ bằng hình tham chiếu", uc: "BODY-03", p: "m", priority: "S", appbar: { title: "Ước lượng % mỡ", back: "MB-16" }, body: [
    T("Chọn hình gần giống vóc dáng của bạn nhất. Đây là ước lượng, sai số khoảng ±3 %."),
    ROW([CARD([IMG(110, "Hình 18–20 %"), TM("18–20 %", { align: "center" })], { grow: true }), CARD([IMG(110, "Hình 22–25 %"), TM("22–25 %", { align: "center" })], { grow: true, selected: true })]),
    ROW([CARD([IMG(110, "Hình 26–29 %"), TM("26–29 %", { align: "center" })], { grow: true }), CARD([IMG(110, "Hình 30–34 %"), TM("30–34 %", { align: "center" })], { grow: true })]),
    TM("Hình minh hoạ theo giới tính trong hồ sơ của bạn."), BTN("Dùng 23,5 %", "p", { to: "MB-16" }),
  ] },
  { id: "MB-16c", title: "Nhập chỉ số từ ảnh phiếu InBody", uc: "BODY-04", p: "m", priority: "C", appbar: { title: "Đọc phiếu InBody", back: "MB-16" }, body: [
    IMG(170, "Ảnh phiếu InBody bạn vừa chụp"),
    NOTE("AI đã đọc được 4 chỉ số. Kiểm tra lại trước khi lưu – số in mờ có thể đọc sai."),
    INPUT("Cân nặng", "62,1", "kg"), INPUT("% mỡ cơ thể", "22,8", "%"), INPUT("Khối lượng cơ", "24,3", "kg"), INPUT("Ngày đo", "15/12/2026"),
    BTN("Xác nhận và lưu", "p", { to: "MB-15s" }),
  ] },
  // ===== Kế hoạch & dinh dưỡng =====
  { id: "MB-38", title: "Kế hoạch của tôi", uc: "PLAN-08, PLAN-15", p: "m", appbar: { title: "Kế hoạch của tôi", back: "MB-10" }, body: [
    CARD([ROW([TM("ĐANG ÁP DỤNG"), BADGE("Đã duyệt")], { justify: "SPACE_BETWEEN" }), H2("Toàn thân × 3 · Giảm mỡ"), TM("Tuần 2/8 · PT Minh duyệt 12/12"), PROG(25, "Checkpoint giữa kỳ: 06/01", "")]),
    CARD([ROW([ICON("sparkles"), COL([TB("Dinh dưỡng"), TM("1.650 kcal/ngày · 4 bữa")], { grow: true }), ICON("chevron-right")])], { to: "MB-31" }),
    LIST([["Hồ sơ tập luyện", "Giảm mỡ · 3 buổi · 45 phút", "chevron-right", { to: "MB-06" }], ["Hồ sơ dinh dưỡng", "Không ăn hải sản", "chevron-right", { to: "MB-36" }], ["Checkpoint giữa kỳ", "Mở từ 06/01 · Xem trước", "chevron-right", { to: "MB-28" }]]),
    BTN("Yêu cầu kế hoạch mới", "s", { to: "MB-06" }), TM("Kế hoạch mới thay kế hoạch hiện tại từ ngày kế tiếp.", { align: "center" }),
  ] },
  { id: "MB-37", title: "Đề xuất lịch mới", uc: "PLAN-14", p: "m", appbar: { title: "Đề xuất lịch mới", back: "MB-25" }, body: [
    T("Hai tuần qua bạn bỏ lỡ 3 buổi. Thử lịch nhẹ hơn để giữ nhịp, rồi tăng lại khi ổn định."),
    CARD([TM("HIỆN TẠI"), TB("3 buổi/tuần · 45 phút"), TM("T2 · T4 · T6")]),
    CARD([ROW([TM("ĐỀ XUẤT"), BADGE("Mới")], { justify: "SPACE_BETWEEN" }), TB("2 buổi/tuần · 30 phút"), TM("T3 · T7 · Toàn thân rút gọn")], { selected: true }),
    NOTE("Chuỗi tuần tập vẫn được giữ. Bạn có thể quay lại lịch 3 buổi bất cứ lúc nào."),
    SP(20), BTN("Dùng lịch đề xuất", "p", { to: "MB-10" }), BTN("Giữ lịch hiện tại", "g", { to: "MB-10" }),
  ] },
  { id: "MB-28", title: "Checkpoint giữa kỳ", uc: "PLAN-16", p: "m", priority: "S", appbar: { title: "Checkpoint giữa kỳ", back: "MB-38" }, body: [
    CARD([TM("SAU 4 TUẦN"), ROW([COL([TM("Chuyên cần"), NUM("10/12")]), COL([TM("Cân nặng"), NUM("−1,6 kg")]), COL([TM("% mỡ"), NUM("−0,9 %")])], { justify: "SPACE_BETWEEN" })]),
    H3("Việc cần làm"),
    LIST([["Đo lại chỉ số cơ thể", "Đã xong 15/12", "check"], ["Chụp ảnh tiến trình", "Cùng góc chụp lần trước", "chevron-right", { to: "MB-27" }], ["Đánh giá độ khó", "Giúp điều chỉnh 4 tuần sau", "chevron-right"]]),
    H3("4 tuần qua thế nào?"), CHIPS(["Quá nhẹ", "Vừa sức", "Hơi nặng"], [1]),
    BTN("Hoàn tất checkpoint", "p", { to: "MB-38" }),
  ] },
  { id: "MB-36", title: "Hồ sơ dinh dưỡng", uc: "PLAN-02", p: "m", priority: "C", appbar: { title: "Hồ sơ dinh dưỡng", back: "MB-38" }, body: [
    H3("Bạn muốn được tư vấn ở mức nào?"), RADIO([["Gợi ý chung", "Lượng calo và cân bằng các nhóm chất"], ["Thực đơn mẫu", "Gợi ý món cho từng bữa"]], 1),
    H3("Số bữa mỗi ngày"), CHIPS(["3 bữa", "4 bữa", "5 bữa"], [1]),
    INPUT("Thực phẩm không ăn / dị ứng", "VD: hải sản, đậu phộng"), INPUT("Thói quen", "VD: ăn trưa ở văn phòng"),
    BTN("Lưu và tạo thực đơn", "p", { to: "MB-31" }),
  ] },
  { id: "MB-31", title: "Kế hoạch dinh dưỡng", uc: "PLAN-04, PLAN-05, NFR-04", p: "m", priority: "C", appbar: { title: "Dinh dưỡng", back: "MB-38", action: "settings", actionTo: "MB-36" }, body: [
    CARD([TM("MỤC TIÊU HÔM NAY"), NUM("1.650 kcal"), ROW([TM("Đạm 110 g"), TM("Tinh bột 170 g"), TM("Béo 55 g")], { justify: "SPACE_BETWEEN" })]),
    NOTE("Cân nặng tuần này giảm 0,6 kg nên thực đơn giữ nguyên. Hệ thống tự điều chỉnh mỗi tuần theo cân nặng bạn nhập."),
    TABS(["Sáng", "Trưa", "Phụ", "Tối"], 1),
    LIST([["Cơm gạo lứt + ức gà áp chảo", "520 kcal · 42 g đạm", ""], ["Rau luộc + canh bí", "90 kcal", ""], ["Phương án thay: bún gà ít mỡ", "480 kcal · 35 g đạm", "swap"]]),
    TM("Gợi ý tham khảo, không thay thế tư vấn của chuyên gia dinh dưỡng."),
  ] },
  // ===== Lịch hẹn & tin nhắn PT =====
  { id: "MB-29", title: "Lịch hẹn PT", uc: "APPT-06", p: "m", priority: "S", appbar: { title: "Lịch hẹn PT", back: "MB-26", action: "plus", actionTo: "MB-29b" }, body: [
    CARD([ROW([["avatar", 48, {}], COL([TB("Lê Quang Minh"), TM("PT phụ trách · Còn 6 buổi")], { grow: true }), ICON("message")], {})], { to: "MB-30" }),
    TABS(["Sắp tới", "Đã qua"], 0),
    LIST([["Thứ Sáu 18/12 · 18:00", "Toàn thân B · Đã xác nhận", "chevron-right", { to: "MB-29c" }], ["Thứ Ba 22/12 · 18:00", "Chờ PT xác nhận", "chevron-right"]]),
    BTN("Đặt lịch mới", "p", { to: "MB-29b" }),
  ] },
  { id: "MB-29b", title: "Đặt lịch hẹn PT", uc: "APPT-02", p: "m", priority: "S", appbar: { title: "Đặt lịch với PT Minh", back: "MB-29" }, body: [
    ["week", 7, { done: [], today: 3 }], H3("Khung giờ trống – Thứ Năm 17/12"),
    CHIPS(["06:00", "07:00", "17:00", "18:00", "19:00", "20:00"], [3]),
    INPUT("Ghi chú cho PT", "VD: muốn tập kỹ thuật squat"),
    NOTE("Huỷ hoặc dời trước 12 giờ để không bị trừ buổi. Còn 6 buổi PT."),
    BTN("Gửi yêu cầu đặt lịch", "p", { to: "MB-29" }),
  ] },
  { id: "MB-29c", title: "Chi tiết lịch hẹn – huỷ/dời", uc: "APPT-04", p: "m", priority: "S", appbar: { title: "Lịch hẹn", back: "MB-29" }, body: [
    CARD([ROW([TB("Thứ Sáu 18/12/2026"), BADGE("Đã xác nhận")], { justify: "SPACE_BETWEEN" }), NUM("18:00 – 19:00"), TM("PT Lê Quang Minh · Khu tạ tự do"), TM("Nội dung: Toàn thân B")]),
    NOTE("Còn hơn 12 giờ trước buổi hẹn: huỷ hoặc dời sẽ không bị trừ buổi."),
    SP(160), BTN("Dời lịch", "s", { to: "MB-29b" }), BTN("Huỷ buổi hẹn", "d", { to: "MB-29" }),
  ] },
  { id: "MB-30", title: "Tin nhắn với PT", uc: "CHAT-01", p: "m", priority: "S", appbar: { title: "PT Lê Quang Minh", back: "MB-26", action: "info", actionTo: "MB-30r" }, body: [
    TM("Hôm nay", { align: "center" }),
    MSG("Chào Hà, hôm qua tập Ngày 2 thấy thế nào em?", "them", "08:12"),
    MSG("Ổn anh ạ, nhưng Romanian deadlift em thấy hơi mỏi lưng dưới", "me", "08:30"),
    MSG("Tuần này giảm còn 30 kg và giữ lưng thẳng nhé. Thứ Sáu anh xem lại tư thế cho em.", "them", "08:41"),
    MSG("Dạ em cảm ơn anh!", "me", "08:42"),
    SP(40), ROW([INPUT("", "Nhắn cho PT Minh…", "", { grow: true }), BTN("Gửi", "p")], { align: "MAX" }),
  ] },
  { id: "MB-30r", title: "Báo cáo tin nhắn", uc: "CHAT-02", p: "m", priority: "C", appbar: { title: "PT Lê Quang Minh" }, body: [MSG("Chào Hà, hôm qua tập Ngày 2 thấy thế nào em?", "them", "08:12"), ["lines", 4, {}]], overlay: { type: "sheet", blocks: [
    H2("Báo cáo cuộc trò chuyện"), TM("Chỉ quản trị viên xem các tin nhắn bạn báo cáo. PT không biết ai báo cáo."),
    RADIO([["Lời lẽ xúc phạm", ""], ["Quấy rối", ""], ["Quảng cáo, lừa đảo", ""], ["Lý do khác", ""]], 0),
    BTN("Gửi báo cáo", "d", { to: "MB-30" }), BTN("Huỷ", "g", { to: "MB-30" }),
  ] }, state: true },
  { id: "MB-39", title: "Thư viện bài tập", uc: "EXE-01, EXE-02", p: "m", appbar: { title: "Thư viện bài tập", back: "MB-26" }, body: [
    INPUT("", "Tìm bài tập, nhóm cơ…"), CHIPS(["Yêu thích", "Thân dưới", "Thân trên", "Bụng", "Cardio"], [1]),
    LIST([["Squat với tạ đòn", "Đùi trước · Mông · Có video", "check"], ["Hip hinge với tạ đơn", "Đùi sau · Mông · Có video", "chevron-right", { to: "MB-12" }], ["Bulgarian split squat", "Đùi trước · Mông · Có video", "chevron-right"], ["Máy gập chân nằm", "Đùi sau · Máy", "chevron-right"], ["Hip thrust", "Mông · Có video", "chevron-right"]]),
    TM("Dấu ✓: bài yêu thích – AI ưu tiên chọn khi tạo kế hoạch."),
  ] },

  // ===== Mobile PT =====
  { id: "TR-04", title: "Lịch hẹn (PT)", uc: "APPT-03, APPT-06", p: "m", priority: "S", tnav: "Appts", appbar: { title: "Lịch hẹn", root: true, action: "settings", actionTo: "TP-05" }, body: [
    H3("Chờ xác nhận (2)"),
    CARD([ROW([["avatar", 40, {}], COL([TB("Nguyễn Thu Hà"), TM("Thứ Ba 22/12 · 18:00 · “Muốn tập kỹ thuật squat”")], { grow: true })]), ROW([BTN("Từ chối", "s", { grow: true }), BTN("Xác nhận", "p", { grow: true })])]),
    H3("Hôm nay"),
    LIST([["17:00 · Nguyễn Thu Hà", "Toàn thân B · Buổi 5/8", "chevron-right", { to: "TR-05" }], ["18:30 · Trần Đức Huy", "Đẩy – Kéo · Buổi 9/24", "chevron-right"], ["20:00 · Lê Thảo", "Đánh giá đầu vào", "chevron-right"]], { avatar: true }),
  ] },
  { id: "TR-05", title: "Xác nhận buổi PT", uc: "PLAN-11, APPT-05", p: "m", priority: "S", appbar: { title: "Buổi 17:00 · Thu Hà", back: "TR-04" }, body: [
    CARD([ROW([TB("Toàn thân B · Buổi 5/8"), BADGE("Đang dạy")], { justify: "SPACE_BETWEEN" }), TM("17:00 – 18:00 · Khu tạ tự do")]),
    LIST([["Squat với tạ đòn", "4 × 8 · 45 kg", "check"], ["Romanian deadlift", "3 × 10 · 30 kg", "check"], ["Bulgarian split squat", "3 × 10", "check"], ["Hip thrust", "3 × 12", ""]]),
    INPUT("Ghi chú buổi tập", "VD: lưng dưới ổn hơn, tuần sau tăng 2,5 kg"),
    BTN("Xác nhận hoàn thành buổi", "p", { to: "TR-04" }), BTN("Học viên vắng mặt", "g", { to: "TR-04" }), TM("Vắng mặt không báo trước vẫn trừ 1 buổi PT.", { align: "center" }),
  ] },
  { id: "TR-06", title: "Tin nhắn (PT)", uc: "CHAT-01", p: "m", priority: "S", tnav: "Msg", appbar: { title: "Tin nhắn", root: true, action: "search" }, body: [
    LIST([["Nguyễn Thu Hà", "Dạ em cảm ơn anh! · 08:42", "chevron-right", { to: "TR-08" }], ["Lê Văn Nam", "Anh ơi tuần này em bận… · Hôm qua", "chevron-right"], ["Phạm An", "Đã gửi kế hoạch mới · 15/12", "chevron-right"], ["Đỗ Mai", "Ok anh · 12/12", "chevron-right"]], { avatar: true }),
  ] },
  { id: "TR-08", title: "Trò chuyện với học viên", uc: "CHAT-01", p: "m", priority: "S", appbar: { title: "Nguyễn Thu Hà", back: "TR-06", action: "user", actionTo: "TR-03" }, body: [
    TM("Hôm nay", { align: "center" }),
    MSG("Chào Hà, hôm qua tập Ngày 2 thấy thế nào em?", "me", "08:12"),
    MSG("Ổn anh ạ, nhưng Romanian deadlift em thấy hơi mỏi lưng dưới", "them", "08:30"),
    MSG("Tuần này giảm còn 30 kg và giữ lưng thẳng nhé. Thứ Sáu anh xem lại tư thế cho em.", "me", "08:41"),
    MSG("Dạ em cảm ơn anh!", "them", "08:42"),
    SP(40), ROW([INPUT("", "Nhắn cho Thu Hà…", "", { grow: true }), BTN("Gửi", "p")], { align: "MAX" }),
  ] },
  { id: "TR-07", title: "Ảnh tiến trình được chia sẻ", uc: "BODY-10", p: "m", priority: "S", appbar: { title: "Ảnh của Thu Hà", back: "TR-03", action: "lock" }, body: [
    ROW([TM("02/11/2026", { grow: true, align: "center" }), TM("14/12/2026", { grow: true, align: "center" })]),
    ["imgs", 300, ["Ảnh trước", "Ảnh sau"], {}],
    CARD([ROW([ICON("sparkles"), TB("Nhận xét từ AI")]), T("Đường eo trông gọn hơn so với 6 tuần trước. Tư thế vai cân đối hơn.")]),
    NOTE("Học viên chia sẻ 2 ảnh này với bạn. Quyền xem tự hết khi kết thúc phân công."),
  ] },

  // ===== Đăng nhập Web =====
  { id: "W-01", title: "Đăng nhập Web (Admin / PT)", uc: "AUTH-02", p: "w", body: [
    ["logo", 0, {}], H2("Đăng nhập"), TM("Dành cho chủ phòng tập, lễ tân và huấn luyện viên"),
    INPUT("Email hoặc số điện thoại", "minh.pt@sblfitness.vn"), INPUT("Mật khẩu", "••••••••"),
    ROW([CHECK("Ghi nhớ đăng nhập", true), TM("Quên mật khẩu?")], { justify: "SPACE_BETWEEN" }),
    BTN("Đăng nhập", "p", { to: "W-02" }),
  ] },
  { id: "W-02", title: "Đổi mật khẩu lần đầu (PT)", uc: "AUTH-06", p: "w", body: [
    ["logo", 0, {}], H2("Đặt mật khẩu của bạn"),
    T("Tài khoản do chủ phòng tập tạo. Lần đăng nhập đầu tiên, hãy đổi sang mật khẩu của riêng bạn."),
    INPUT("Mật khẩu tạm", "••••••••"), INPUT("Mật khẩu mới", "Tối thiểu 8 ký tự, có chữ và số"), INPUT("Nhập lại mật khẩu mới", "••••••••"),
    BTN("Lưu và vào Trainer Portal", "p", { to: "TP-01" }),
  ] },

  // ===== Trainer Portal =====
  { id: "TP-03", title: "Học viên (web)", uc: "PLAN-18", p: "w", menu: "tp", active: "Học viên", pageTitle: "Học viên phụ trách", body: [
    ROW([CHIPS(["Tất cả (18)", "Vắng ≥ 7 ngày (2)", "Chờ duyệt (3)", "Chưa có kế hoạch (1)"], [0]), INPUT("", "Tìm học viên…", "", { w: 320 })], { justify: "SPACE_BETWEEN" }),
    TABLE(["Học viên", "Mục tiêu", "Kế hoạch", "Chuyên cần 4 tuần", "Lần tập gần nhất", ""], [["Lê Thảo", "Tăng cơ", "Chưa có", "—", "Hôm nay", "Soạn kế hoạch"], ["Nguyễn Thu Hà", "Giảm mỡ", "Toàn thân × 3", "10/12", "Hôm nay", "→"], ["Lê Văn Nam", "Sức khoẻ chung", "Toàn thân × 2", "2/8", "21 ngày trước", "→"], ["Phạm An", "Tăng cơ", "Chờ duyệt", "11/16", "Hôm qua", "→"]], { to: "TP-04" }),
  ] },
  { id: "TP-04", title: "Soạn kế hoạch cho học viên", uc: "PLAN-06", p: "w", menu: "tp", active: "Học viên", pageTitle: "Soạn kế hoạch cho Lê Thảo", back: "TP-03", body: [
    COLS([
      [CARD([TM("HỒ SƠ"), TB("Nữ · 29 tuổi · Tăng cơ"), T("InBody 14/12: 54,0 kg · 26 % mỡ"), TM("Rảnh: T3 · T5 · T7 · tối đa 60 phút")]), CARD([TM("KIỂM TRA TỰ ĐỘNG"), CHECK("Không xếp vào ngày nghỉ cố định", true), CHECK("Thời lượng ≤ 60 phút", true), CHECK("Không có bài chống chỉ định", true)])],
      [ROW([CHIPS(["Toàn thân × 3", "Trên – Dưới × 4"], [0]), BTN("AI gợi ý bài cho buổi này", "s")], { justify: "SPACE_BETWEEN" }), TABS(["T3 · Toàn thân A", "T5 · Toàn thân B", "T7 · Toàn thân C"], 0),
        TABLE(["Bài tập", "Hiệp × Lần", "Nghỉ", ""], [["Goblet squat", "3 × 12", "90 s", "Sửa · Xoá"], ["Hip thrust", "3 × 12", "90 s", "Sửa · Xoá"], ["Lat pulldown", "3 × 12", "90 s", "Sửa · Xoá"], ["+ Thêm bài từ thư viện", "", "", ""]]),
        ROW([TM("Ước tính 52 phút · 2 checkpoint (tuần 4, tuần 8)", { grow: true }), BTN("Lưu nháp", "s"), BTN("Áp dụng cho học viên", "p", { to: "TP-03" })], { align: "CENTER" })],
    ], { ratio: [1, 2] }),
  ] },
  { id: "TP-05", title: "Lịch hẹn & khung giờ rảnh", uc: "APPT-01, APPT-03, APPT-05", p: "w", menu: "tp", active: "Lịch hẹn", pageTitle: "Lịch hẹn", action: "+ Thêm khung giờ rảnh", body: [
    ROW([TM("‹ Tuần 14/12 – 20/12/2026 ›"), CHIPS(["Tuần", "Danh sách"], [0])], { justify: "SPACE_BETWEEN" }),
    TABLE(["Giờ", "T2 14", "T3 15", "T4 16", "T5 17", "T6 18", "T7 19"], [["06:00", "Rảnh", "—", "Rảnh", "—", "Rảnh", "Rảnh"], ["17:00", "Thu Hà", "Rảnh", "Thu Hà", "Rảnh", "Rảnh", "—"], ["18:00", "Rảnh", "Đức Huy", "Rảnh", "Rảnh", "Thu Hà", "—"], ["18:30", "—", "—", "Đức Huy", "—", "—", "—"], ["20:00", "Lê Thảo", "—", "Lê Thảo", "—", "—", "—"]]),
    CARD([ROW([TB("Chờ xác nhận (2)"), TM("Thu Hà · T3 22/12 18:00 · Võ Khang · T5 24/12 19:00")], { justify: "SPACE_BETWEEN" }), ROW([BTN("Xem và xác nhận", "s", { to: "TR-04" })], { justify: "MAX" })]),
    NOTE("Học viên chỉ đặt được vào khung “Rảnh”. Đánh dấu vắng mặt sau giờ hẹn sẽ trừ buổi theo quy định."),
  ] },
  { id: "TP-06", title: "Thư viện bài tập (PT)", uc: "EXE-01, EXE-03", p: "w", menu: "tp", active: "Thư viện bài tập", pageTitle: "Thư viện bài tập", action: "+ Tạo bài tập", body: [
    ROW([INPUT("", "Tìm bài tập…", "", { w: 360 }), CHIPS(["Tất cả (214)", "Của tôi (5)", "Chờ duyệt (1)"], [1])], { justify: "SPACE_BETWEEN" }),
    TABLE(["Bài tập", "Nhóm cơ chính", "Dụng cụ", "Mức va đập", "Video", "Trạng thái"], [["Goblet squat tempo 3-1-1", "Đùi trước · Mông", "Tạ đơn", "Thấp", "Có", "Chờ duyệt"], ["Hip thrust 1 chân", "Mông", "Ghế", "Thấp", "Có", "Đã duyệt"], ["Kéo cáp mặt", "Vai sau", "Cáp", "Thấp", "Có", "Đã duyệt"]]),
    NOTE("Bài tập do PT tạo cần chủ phòng duyệt trước khi AI và học viên dùng được."),
  ] },
  { id: "TP-07", title: "Tin nhắn (web)", uc: "CHAT-01", p: "w", menu: "tp", active: "Tin nhắn", pageTitle: "Tin nhắn", body: [
    COLS([[LIST([["Nguyễn Thu Hà", "Dạ em cảm ơn anh! · 08:42", ""], ["Lê Văn Nam", "Anh ơi tuần này em bận… · Hôm qua", ""], ["Phạm An", "Đã gửi kế hoạch mới · 15/12", ""], ["Đỗ Mai", "Ok anh · 12/12", ""]], { avatar: true })],
      [CARD([ROW([TB("Nguyễn Thu Hà"), TM("Giảm mỡ · Toàn thân × 3 · Xem hồ sơ →")], { justify: "SPACE_BETWEEN" }), DIV(),
        MSG("Chào Hà, hôm qua tập Ngày 2 thấy thế nào em?", "me", "08:12"), MSG("Ổn anh ạ, nhưng Romanian deadlift em thấy hơi mỏi lưng dưới", "them", "08:30"),
        MSG("Tuần này giảm còn 30 kg và giữ lưng thẳng nhé. Thứ Sáu anh xem lại tư thế cho em.", "me", "08:41"), MSG("Dạ em cảm ơn anh!", "them", "08:42"),
        ROW([INPUT("", "Nhắn cho Thu Hà…", "", { grow: true }), BTN("Gửi", "p")], { align: "MAX" })])]], { ratio: [1, 2] }),
  ] },

  // ===== Web Admin =====
  { id: "AD-04m", title: "Check-in thủ công", uc: "CHK-06, NFR-05", p: "w", menu: "ad", active: "Check-in trực tiếp", pageTitle: "Check-in trực tiếp", body: JSON.parse(JSON.stringify(HS["AD-04"].body)), overlay: { type: "modal", blocks: [
    H2("Check-in thủ công"), INPUT("Hội viên", "Đỗ Mai · 0903 111 222"),
    CARD([ROW([TB("Gói 1 tháng"), BADGE("Còn 14 ngày")], { justify: "SPACE_BETWEEN" }), TM("Hợp lệ – có thể check-in")]),
    INPUT("Lý do", "VD: Kiosk không nhận diện, quên điện thoại"), TM("Thao tác được ghi vào nhật ký hệ thống."),
    ROW([BTN("Huỷ", "s", { grow: true, to: "AD-04" }), BTN("Check-in", "p", { grow: true, to: "AD-04" })]),
  ] }, state: true },
  { id: "AD-09", title: "Nhập dữ liệu InBody – tải file", uc: "BODY-01", p: "w", menu: "ad", active: "Nhập dữ liệu InBody", pageTitle: "Nhập dữ liệu InBody", body: [
    STEP(3, 0),
    CARD([ICON("body", "", { align: "center" }), H3("Kéo thả file CSV xuất từ máy InBody vào đây", { align: "center" }), TM("Hoặc chọn file · Tối đa 5 MB · Bắt buộc có cột: mã hội viên hoặc SĐT, ngày đo, cân nặng, chiều cao", { align: "center" }), ROW([BTN("Chọn file", "s", { to: "AD-09b" })], { justify: "CENTER" })], { tint: "brand" }),
    H3("Các lần nhập gần đây"),
    TABLE(["Thời gian", "File", "Dòng hợp lệ", "Dòng lỗi", "Người nhập", ""], [["02/12/2026 09:10", "inbody_0212.csv", "42", "1", "Chủ phòng", "Tải báo cáo"], ["15/11/2026 09:05", "inbody_1511.csv", "38", "0", "Chủ phòng", "Tải báo cáo"]]),
  ] },
  { id: "AD-09b", title: "Nhập dữ liệu InBody – xem trước", uc: "BODY-01, BODY-07", p: "w", menu: "ad", active: "Nhập dữ liệu InBody", pageTitle: "Xem trước: inbody_1612.csv", back: "AD-09", body: [
    STEP(3, 1),
    KPIS([["Tổng số dòng", "45", ""], ["Hợp lệ", "41", "Sẽ được lưu"], ["Cần xử lý", "2", "Không khớp hội viên"], ["Bỏ qua", "2", "Trùng lần đo"]]),
    TABLE(["Dòng", "Mã / SĐT", "Ngày đo", "Cân nặng", "% mỡ", "Kết quả", ""], [["12", "0912 345 678", "16/12/2026", "62,1", "22,8", "Hợp lệ", ""], ["13", "HV-0381", "16/12/2026", "70,4", "17,9", "Hợp lệ", ""], ["27", "0987 000 111", "16/12/2026", "58,2", "28,1", "Không khớp", "Chọn hội viên"], ["31", "HV-0122", "02/12/2026", "66,0", "20,3", "Trùng – bỏ qua", ""]], { highlight: 2 }),
    ROW([TM("Mỗi lần đo được đánh giá thể trạng tự động; hội viên nhận thông báo có chỉ số mới.", { grow: true }), BTN("Huỷ", "s", { to: "AD-09" }), BTN("Nhập 41 dòng hợp lệ", "p", { to: "AD-09" })], { align: "CENTER" }),
  ] },
  { id: "AD-10", title: "Phân công PT", uc: "ADM-03", p: "w", menu: "ad", active: "Huấn luyện viên", pageTitle: "Phân công huấn luyện viên", back: "AD-11", body: [
    TABS(["Chưa có PT (3)", "Đã phân công"], 0),
    COLS([[TABLE(["Hội viên", "Gói", "Mục tiêu", "Khung giờ rảnh", ""], [["Lê Thảo", "3 tháng + 8 PT", "Tăng cơ", "Tối T3 · T5 · T7", "Đang chọn"], ["Hoàng Linh", "3 tháng + 8 PT", "Giảm mỡ", "Sáng T2 · T4 · T6", "Chọn PT"], ["Bùi Quang", "1 tháng + 4 PT", "Phục hồi", "Trưa các ngày", "Chọn PT"]], { highlight: 0 })],
      [CARD([H3("Gợi ý PT cho Lê Thảo"), LIST([["Ngô Lan", "Tăng cơ · Nữ · 12/15 học viên · Trùng 3/3 khung giờ", "check"], ["Lê Quang Minh", "Giảm mỡ · 18/20 học viên · Trùng 2/3", ""], ["Vũ Tùng", "Phục hồi · 9/15 học viên · Trùng 1/3", ""]]), BTN("Phân công Ngô Lan", "p", { to: "AD-11" })])]], { ratio: [3, 2] }),
  ] },
  { id: "AD-11", title: "Huấn luyện viên", uc: "ADM-02, RPT-04", p: "w", menu: "ad", active: "Huấn luyện viên", pageTitle: "Huấn luyện viên", action: "+ Tạo tài khoản PT", body: [
    ROW([CHIPS(["Đang làm (4)", "Tạm nghỉ (1)"], [0]), BTN("Phân công hội viên (3 chờ)", "s", { to: "AD-10" })], { justify: "SPACE_BETWEEN" }),
    TABLE(["Huấn luyện viên", "Chuyên môn", "Học viên", "Buổi tháng 12", "Tỉ lệ vắng", "Trạng thái", ""], [["Lê Quang Minh", "Giảm mỡ · Người mới", "18/20", "64", "6 %", "Đang hoạt động", "Sửa"], ["Ngô Lan", "Tăng cơ · Nữ", "12/15", "41", "4 %", "Đang hoạt động", "Sửa"], ["Vũ Tùng", "Phục hồi · Sức bền", "9/15", "30", "9 %", "Đang hoạt động", "Sửa"], ["Đặng Khoa", "Sức mạnh", "0/15", "0", "—", "Tạm ẩn", "Sửa"]]),
    NOTE("Tài khoản PT mới nhận mật khẩu tạm qua SMS và phải đổi mật khẩu ở lần đăng nhập đầu tiên."),
  ] },
  { id: "AD-12", title: "Giao dịch", uc: "PAY-05", p: "w", menu: "ad", active: "Giao dịch", pageTitle: "Giao dịch", action: "Xuất Excel", body: [
    ROW([INPUT("", "Mã giao dịch, hội viên, SĐT…", "", { w: 360 }), CHIPS(["Tất cả", "Thành công", "Thất bại", "Cần hoàn tiền (1)"], [0])], { justify: "SPACE_BETWEEN" }),
    TABLE(["Thời gian", "Mã giao dịch", "Hội viên", "Nội dung", "Số tiền", "Kênh", "Trạng thái", ""], [["16/12 14:18", "GD-20261216-0148", "Nguyễn Thu Hà", "Gia hạn 3 tháng", "1.350.000đ", "Ví", "Thành công", "Xem"], ["16/12 11:02", "GD-20261216-0131", "Trần Minh", "Gói 1 tháng", "600.000đ", "Thẻ", "Cần hoàn tiền", "Hoàn tiền"], ["15/12 20:41", "GD-20261215-0119", "Phạm An", "Gói 3 tháng", "1.500.000đ", "Ví", "Thất bại", "Xem"], ["15/12 17:10", "QT-20261215-0044", "Võ Khang", "Gói 1 tháng", "600.000đ", "Tại quầy", "Thành công", "Xem"]], { highlight: 1, to: "AD-12r" }),
  ] },
  { id: "AD-12r", title: "Hoàn tiền", uc: "PAY-06, NFR-05", p: "w", menu: "ad", active: "Giao dịch", pageTitle: "Giao dịch", body: [["lines", 8, {}]], overlay: { type: "modal", blocks: [
    H2("Hoàn tiền cho Trần Minh"),
    CARD([ROW([TM("Mã giao dịch"), TB("GD-20261216-0131")], { justify: "SPACE_BETWEEN" }), ROW([TM("Lý do"), TB("Tiền về sau khi gói đã tự huỷ")], { justify: "SPACE_BETWEEN" }), ROW([TM("Số tiền"), TB("600.000đ")], { justify: "SPACE_BETWEEN" })]),
    RADIO([["Hoàn qua cổng thanh toán", "3–7 ngày làm việc"], ["Kích hoạt lại gói thay vì hoàn tiền", "Nếu hội viên đồng ý"]], 0),
    TM("Không thể huỷ sau khi gửi yêu cầu hoàn tiền. Thao tác được ghi nhật ký."),
    ROW([BTN("Quay lại", "s", { grow: true, to: "AD-12" }), BTN("Hoàn 600.000đ", "d", { grow: true, to: "AD-12" })]),
  ] }, state: true },
  { id: "AD-13", title: "Yêu cầu bảo lưu", uc: "PKG-06", p: "w", menu: "ad", active: "Yêu cầu", pageTitle: "Yêu cầu", body: [
    TABS(["Bảo lưu (2)", "Tư vấn & tập thử (5)"], 0, { to: "AD-14" }),
    TABLE(["Hội viên", "Gói", "Thời gian bảo lưu", "Lý do", "Đã bảo lưu", "Trạng thái", ""], [["Nguyễn Thu Hà", "3 tháng + 8 PT", "21/12 → 27/12 (7 ngày)", "Đi công tác", "0/15 ngày", "Chờ duyệt", "Duyệt · Từ chối"], ["Trần Đức Huy", "12 tháng", "01/12 → 15/12 (15 ngày)", "Ốm", "15/15 ngày", "Đã duyệt", ""]]),
    NOTE("Khi duyệt, ngày hết hạn gói tự lùi tương ứng và hội viên không check-in được trong thời gian bảo lưu."),
  ] },
  { id: "AD-14", title: "Yêu cầu tư vấn & tập thử", uc: "ADM-08, LAND-04", p: "w", menu: "ad", active: "Yêu cầu", pageTitle: "Yêu cầu", body: [
    TABS(["Bảo lưu (2)", "Tư vấn & tập thử (5)"], 1, { to: "AD-13" }),
    TABLE(["Gửi lúc", "Họ tên", "SĐT", "Khung giờ muốn tập thử", "Nguồn", "Trạng thái", ""], [["16/12 09:20", "Trịnh Hoa", "0911 222 333", "Tối 18–20h", "Trang giới thiệu", "Mới", "Gọi · Hẹn"], ["15/12 21:05", "Lý Nam", "0988 777 666", "Sáng 6–8h", "Trang giới thiệu", "Đã lên lịch", "17/12 06:30"], ["14/12 12:40", "Mai Anh", "0905 444 555", "Trưa", "Trang giới thiệu", "Đã xử lý", "Đã đăng ký gói"]]),
  ] },
  { id: "AD-15", title: "Khuyến mãi", uc: "ADM-05, PAY-02", p: "w", menu: "ad", active: "Gói tập", pageTitle: "Gói tập", action: "+ Tạo mã khuyến mãi", body: [
    TABS(["Gói tập", "Khuyến mãi"], 1, { to: "AD-06" }),
    TABLE(["Mã", "Ưu đãi", "Áp dụng cho", "Hiệu lực", "Đã dùng", "Trạng thái", ""], [["NAMMOI", "−10 %", "Gói từ 3 tháng", "01/12 → 31/12/2026", "37/100", "Đang chạy", "Sửa"], ["BANBE", "−150.000đ", "Mọi gói", "01/11 → 31/01/2027", "12/50", "Đang chạy", "Sửa"], ["BLACKFRIDAY", "−20 %", "Gói 12 tháng", "27/11 → 30/11/2026", "18/30", "Đã hết hạn", "Xem"]]),
  ] },
  { id: "AD-16", title: "Bài tập – duyệt", uc: "EXE-03, EXE-04", p: "w", menu: "ad", active: "Bài tập", pageTitle: "Bài tập", action: "+ Thêm bài tập", body: [
    ROW([INPUT("", "Tìm bài tập…", "", { w: 360 }), CHIPS(["Tất cả (214)", "Chờ duyệt (1)", "Đã ẩn (6)"], [1])], { justify: "SPACE_BETWEEN" }),
    COLS([[TABLE(["Bài tập", "Người tạo", "Nhóm cơ", "Gửi lúc", "Trạng thái"], [["Goblet squat tempo 3-1-1", "PT Ngô Lan", "Đùi trước · Mông", "15/12", "Chờ duyệt"]], { highlight: 0 })],
      [CARD([IMG(160, "Video hướng dẫn"), TB("Goblet squat tempo 3-1-1"), TM("Tạ đơn · Va đập thấp · Chống chỉ định: đau gối cấp"), ROW([BTN("Từ chối", "s", { grow: true }), BTN("Duyệt", "p", { grow: true })])])]], { ratio: [3, 2] }),
  ] },
  { id: "AD-17", title: "Mục tiêu & kiểu lịch tập", uc: "ADM-10", p: "w", menu: "ad", active: "Mục tiêu & lịch tập", pageTitle: "Mục tiêu & kiểu lịch tập", action: "+ Thêm mục tiêu", body: [
    TABS(["Mục tiêu", "Kiểu lịch", "Hình tham chiếu % mỡ"], 0, { to: "AD-18" }),
    TABLE(["Mục tiêu", "Cần PT soạn kế hoạch", "Kiểu lịch phù hợp", "Hội viên đang chọn", "Trạng thái", ""], [["Giảm mỡ", "Không", "Toàn thân · Trên – Dưới", "142", "Bật", "Sửa"], ["Tăng cơ", "Không", "Trên – Dưới · Đẩy – Kéo – Chân", "96", "Bật", "Sửa"], ["Phục hồi sau chấn thương", "Có", "Toàn thân", "8", "Bật", "Sửa"], ["Sức bền", "Không", "Toàn thân", "31", "Bật", "Sửa"]]),
    NOTE("Mục tiêu “Cần PT soạn kế hoạch” sẽ không dùng AI; hội viên phải có PT phụ trách mới chọn được."),
  ] },
  { id: "AD-18", title: "Hình tham chiếu % mỡ", uc: "ADM-11", p: "w", menu: "ad", active: "Mục tiêu & lịch tập", pageTitle: "Mục tiêu & kiểu lịch tập", body: [
    TABS(["Mục tiêu", "Kiểu lịch", "Hình tham chiếu % mỡ"], 2, { to: "AD-17" }),
    CHIPS(["Nữ", "Nam"], [0]),
    ROW([CARD([IMG(150, "18–20 %"), TB("18–20 %"), TM("Thay ảnh")], { grow: true }), CARD([IMG(150, "22–25 %"), TB("22–25 %"), TM("Thay ảnh")], { grow: true }), CARD([IMG(150, "26–29 %"), TB("26–29 %"), TM("Thay ảnh")], { grow: true }), CARD([IMG(150, "30–34 %"), TB("30–34 %"), TM("Thay ảnh")], { grow: true })]),
    NOTE("Dùng hình minh hoạ, không dùng ảnh người thật. Hình hiển thị cho hội viên khi ước lượng % mỡ."),
  ] },
  { id: "AD-19", title: "Thông báo chung", uc: "NOTI-02", p: "w", menu: "ad", active: "Thông báo", pageTitle: "Thông báo", body: [
    TABS(["Gửi thông báo", "Tin nhắn bị báo cáo (1)"], 0, { to: "AD-20" }),
    COLS([[INPUT("Tiêu đề", "Lịch mở cửa dịp Tết Dương lịch"), INPUT("Nội dung", "Phòng tập mở cửa 7:00–17:00 ngày 01/01/2027…"), H3("Gửi tới"), RADIO([["Tất cả hội viên đang hoạt động", "298 người"], ["Hội viên sắp hết hạn", "21 người"], ["Huấn luyện viên", "4 người"]], 0), ROW([BTN("Lên lịch gửi", "s"), BTN("Gửi ngay", "p")], { justify: "MAX" })],
      [CARD([TM("XEM TRƯỚC TRÊN ĐIỆN THOẠI"), CARD([ROW([ICON("bell"), TB("Lịch mở cửa dịp Tết Dương lịch")]), TM("Phòng tập mở cửa 7:00–17:00 ngày 01/01/2027…")])]), H3("Đã gửi gần đây"), LIST([["Bảo trì máy chạy bộ", "10/12 · 302 người", ""], ["Ưu đãi NAMMOI", "01/12 · 310 người", ""]])]], { ratio: [3, 2] }),
  ] },
  { id: "AD-20", title: "Tin nhắn bị báo cáo", uc: "CHAT-03", p: "w", menu: "ad", active: "Thông báo", pageTitle: "Thông báo", body: [
    TABS(["Gửi thông báo", "Tin nhắn bị báo cáo (1)"], 1, { to: "AD-19" }),
    COLS([[TABLE(["Báo cáo lúc", "Người báo cáo", "Bị báo cáo", "Lý do", "Trạng thái"], [["15/12 22:10", "Hội viên Đỗ Mai", "PT Đặng Khoa", "Lời lẽ xúc phạm", "Chờ xử lý"]], { highlight: 0 })],
      [CARD([TM("TIN NHẮN ĐƯỢC BÁO CÁO"), MSG("Nội dung tin nhắn bị báo cáo hiển thị ở đây", "them", "15/12 21:58"), TM("Quản trị viên chỉ xem được tin nhắn nằm trong báo cáo."), RADIO([["Nhắc nhở", ""], ["Khoá tính năng nhắn tin 7 ngày", ""], ["Không vi phạm", ""]], 0), BTN("Xử lý báo cáo", "p")])]], { ratio: [3, 2] }),
  ] },
  { id: "AD-21", title: "Báo cáo vận hành", uc: "RPT-02, RPT-03, RPT-04, RPT-05", p: "w", menu: "ad", active: "Báo cáo vận hành", pageTitle: "Báo cáo vận hành", action: "Xuất Excel", body: [
    ROW([TABS(["Hội viên", "Lưu lượng check-in", "Hiệu suất PT"], 1), CHIPS(["7 ngày", "Tháng này", "Quý này"], [1])], { justify: "SPACE_BETWEEN" }),
    KPIS([["Lượt check-in", "3.412", "+6 % so với tháng 11"], ["Giờ cao điểm", "18:00–20:00", "41 % lượt"], ["Hội viên hoạt động", "298", "Tỉ lệ vắng ≥ 14 ngày: 9 %"], ["Tỉ lệ gia hạn", "62 %", "Mục tiêu 70 %"]]),
    COLS([[CARD([H3("Lượt check-in theo khung giờ"), CHART(220, "Tháng 12, theo giờ", { kind: "bar" })])], [CARD([H3("Theo thứ trong tuần"), CHART(220, "Tháng 12", { kind: "bar" })])]], { ratio: [2, 1] }),
  ] },
  { id: "AD-22", title: "Trang giới thiệu", uc: "ADM-04", p: "w", menu: "ad", active: "Trang giới thiệu", pageTitle: "Nội dung trang giới thiệu", action: "Xuất bản", body: [
    COLS([[TABS(["Đầu trang", "Gói tập", "Huấn luyện viên", "Liên hệ"], 0), INPUT("Tiêu đề lớn", "Phòng tập gần nhà, có kế hoạch riêng cho bạn"), INPUT("Mô tả", "Kế hoạch tập gợi ý theo mục tiêu, PT duyệt, check-in bằng khuôn mặt…"), INPUT("Nút chính", "Đăng ký tập thử miễn phí"), CARD([IMG(140, "Ảnh/video đầu trang"), TM("Thay ảnh · JPG/MP4 tối đa 20 MB")])],
      [CARD([TM("XEM TRƯỚC"), IMG(260, "Bản xem trước trang giới thiệu"), ROW([TM("Bản nháp lưu lúc 09:42"), BADGE("Nháp")], { justify: "SPACE_BETWEEN" })])]], { ratio: [1, 1] }),
  ] },
  { id: "AD-23", title: "Cài đặt hệ thống", uc: "ADM-09", p: "w", menu: "ad", active: "Cài đặt", pageTitle: "Cài đặt", body: [
    TABS(["Vận hành", "Kế hoạch & nhắc nhở", "Nhật ký hệ thống"], 0, { to: "AD-24" }),
    COLS([[CARD([H3("Phòng tập"), INPUT("Giờ mở cửa", "05:30 – 22:00"), INPUT("Ngày nghỉ lễ", "01/01 · 28/01–03/02/2027")]), CARD([H3("Check-in"), INPUT("Khoảng chống quét lặp", "120", "phút"), INPUT("Số lần thử khuôn mặt trước khi gợi ý QR", "3", "lần")])],
      [CARD([H3("Thanh toán & gói"), INPUT("Giữ gói chờ thanh toán", "15", "phút"), INPUT("Bảo lưu tối đa mỗi gói", "15", "ngày")]), CARD([H3("Lịch hẹn PT"), INPUT("Huỷ/dời không trừ buổi nếu trước", "12", "giờ")]), ROW([BTN("Lưu thay đổi", "p")], { justify: "MAX" })]], { ratio: [1, 1] }),
  ] },
  { id: "AD-24", title: "Nhật ký hệ thống", uc: "ADM-06, NFR-05", p: "w", menu: "ad", active: "Cài đặt", pageTitle: "Cài đặt", body: [
    TABS(["Vận hành", "Kế hoạch & nhắc nhở", "Nhật ký hệ thống"], 2, { to: "AD-23" }),
    ROW([INPUT("", "Tìm theo người thực hiện, đối tượng…", "", { w: 360 }), CHIPS(["Thanh toán", "Check-in thủ công", "Hoàn tiền", "Tài khoản"], [])], { justify: "SPACE_BETWEEN" }),
    TABLE(["Thời gian", "Người thực hiện", "Thao tác", "Đối tượng", "Chi tiết"], [["16/12 18:10", "Chủ phòng", "Check-in thủ công", "Đỗ Mai", "Kiosk không nhận diện"], ["16/12 17:52", "Chủ phòng", "Thu tiền tại quầy", "Ngô Bình", "1.500.000đ · Tiền mặt"], ["16/12 11:30", "Chủ phòng", "Hoàn tiền", "GD-20261216-0131", "600.000đ"], ["15/12 08:00", "Hệ thống", "Tạo tài khoản PT", "Đặng Khoa", "Gửi mật khẩu tạm"]]),
  ] },

  // ===== Kiosk =====
  { id: "KS-08", title: "Gói đang bảo lưu", uc: "CHK-03", p: "k", body: [
    SP(420), ICON("clock", "", { big: true, align: "center" }), H1("Gói đang bảo lưu", { align: "center" }),
    T("Gói của bạn tạm dừng đến 05/01/2027. Muốn tập lại sớm hơn, hãy báo lễ tân.", { align: "center" }),
    SP(200), BTN("Gọi lễ tân", "p", { to: "KS-01" }), BTN("Xong", "s", { to: "KS-01" }),
  ] },
  { id: "KS-09", title: "Đã check-in trước đó", uc: "CHK-01 (BR-07)", p: "k", body: [
    SP(420), ICON("check", "", { big: true, align: "center" }), H1("Bạn đã check-in lúc 07:15", { align: "center" }),
    T("Chúc buổi tập vui!", { align: "center" }), SP(300), TM("Tự quay lại màn hình chờ sau 3 giây", { align: "center" }), PROG(66, "", ""),
  ], auto: { to: "KS-01", t: 3 } },

  // ===== Landing =====
  { id: "L-03", title: "Landing – đã gửi đăng ký tập thử", uc: "LAND-04", p: "lm", body: [
    ROW([["logo", 0, {}], ICON("x")], { justify: "SPACE_BETWEEN" }), SP(80),
    ICON("check", "", { big: true, align: "center" }), H1("Cảm ơn bạn đã đăng ký!", { align: "center" }),
    T("Lễ tân sẽ gọi cho bạn trong hôm nay để chốt giờ tập thử. Buổi tập thử hoàn toàn miễn phí.", { align: "center" }),
    CARD([TB("Mang theo gì?"), TM("Giày thể thao · Khăn · Bình nước")]), BTN("Tải ứng dụng", "p"), BTN("Về trang chủ", "g", { to: "L-02" }),
  ] },
];
for (const e of FULL) { HSCREENS.push(e); HS[e.id] = e; }
// Landing mobile: nút gửi đăng ký → L-03
linkTo("L-02", (x) => x[0] === "btn" && x[1] === "Gửi đăng ký", "L-03");

// ---------- 4. Bố cục các hàng màn hình bổ sung ----------
const addRows = (section, rows) => { const s = HROWS.find((x) => x.section === section); for (const r of rows) s.rows.push(r); };
addRows("Mobile – Hội viên", [
  { title: "Bổ sung · Tài khoản & bảo mật (AUTH)", items: ["MB-04f", "MB-04r", "MB-04s", "MB-26s", "MB-26p", "MB-24d", "MB-24x"] },
  { title: "Bổ sung · Gói, thanh toán, check-in, cơ thể", items: ["MB-33", "MB-33s", "MB-34", "MB-34d", "MB-35", "MB-16b", "MB-16c"] },
  { title: "Bổ sung · Kế hoạch & dinh dưỡng (PLAN)", items: ["MB-38", "MB-37", "MB-28", "MB-36", "MB-31", "MB-39"] },
  { title: "Bổ sung · Lịch hẹn & tin nhắn với PT (APPT, CHAT)", items: ["MB-29", "MB-29b", "MB-29c", "MB-30", "MB-30r"] },
]);
addRows("Mobile – Huấn luyện viên", [{ title: "Bổ sung · Lịch hẹn, xác nhận buổi, tin nhắn, ảnh", items: ["TR-04", "TR-05", "TR-06", "TR-08", "TR-07"] }]);
addRows("Web – Trainer Portal", [
  { title: "Bổ sung · Đăng nhập Web (Admin / PT)", items: ["W-01", "W-02"] },
  { title: "Bổ sung · Học viên, soạn kế hoạch, lịch hẹn", items: ["TP-03", "TP-04", "TP-05"] },
  { title: "Bổ sung · Thư viện bài tập, tin nhắn", items: ["TP-06", "TP-07"] },
]);
addRows("Web – Admin / Lễ tân", [
  { title: "Bổ sung · Quầy: check-in thủ công, giao dịch, hoàn tiền, yêu cầu", items: ["AD-04m", "AD-12", "AD-12r", "AD-13", "AD-14"] },
  { title: "Bổ sung · Hội viên & PT: InBody, phân công", items: ["AD-09", "AD-09b", "AD-11", "AD-10"] },
  { title: "Bổ sung · Danh mục: khuyến mãi, bài tập, mục tiêu, hình % mỡ", items: ["AD-15", "AD-16", "AD-17", "AD-18"] },
  { title: "Bổ sung · Truyền thông, báo cáo, hệ thống", items: ["AD-19", "AD-20", "AD-21", "AD-22", "AD-23", "AD-24"] },
]);
{ const k = HROWS.find((x) => x.section === "Kiosk"); k.rows[0].items.push("KS-08", "KS-09"); }
{ const l = HROWS.find((x) => x.section === "Web Landing"); l.rows[0].items.push("L-03"); }
START_EXTRA.push(["Web · Đăng nhập Admin/PT", "W-01"], ["Trainer · Lịch hẹn", "TR-04"], ["Admin · Nhập InBody", "AD-09"]);


// =====================================================================
// SPEC v2 – thiết kế lại sau Bước 9 (nạp sau spec.js và spec_hifi.js)
// =====================================================================
const EX2 = (name, vi, meta, st, o) => ["ex2", name, vi, meta, st, o || {}];
const OPTS = (items, sel, o) => ["opts", items, sel, o || {}];
const V2 = [
  { id: "MB-11v2", base: "MB-11", fix: ["H-03", "H-20", "H-04"], title: "Buổi tập hôm nay (v2)", uc: "PLAN-08, PLAN-10", p: "m", appbar: { title: "Ngày 2 · Thân dưới", back: "MB-05", action: "info" }, sticky: BTN("Tiếp tục bài 2", "p", { to: "MB-12" }), body: [
    CARD([ROW([COL([TM("TIẾN ĐỘ"), NUM("1/5 bài")]), COL([TM("THỜI GIAN"), NUM("12:40")]), COL([TM("ƯỚC TÍNH"), NUM("45′")])], { justify: "SPACE_BETWEEN" }), PROG(20, "", "")]),
    EX2("Squat với tạ đòn", "Gánh tạ đòn sau vai", "4 hiệp × 8–10 lần", "done"),
    EX2("Romanian deadlift", "Gập hông giữ thẳng chân với tạ đòn", "3 hiệp × 10 lần · Nghỉ 90 giây", "current", { swapTo: "MB-13v2" }),
    EX2("Bulgarian split squat", "Chùng chân một bên, chân sau gác ghế", "3 hiệp × 10 lần mỗi chân", "todo"),
    EX2("Hip thrust", "Đẩy hông với lưng tựa ghế", "3 hiệp × 12 lần", "todo"),
  ], change: ["Nút “⇄ Đổi bài” có chữ, cao 40 px, đặt ngay dưới tên bài đang tập (thay icon trơn)", "Mỗi bài có tên tiếng Việt mô tả động tác dưới tên quốc tế", "Nút “Tiếp tục bài 2” ghim cố định đáy màn hình, không bị nội dung hay toast che"] },
  { id: "MB-13v2", base: "MB-13", fix: ["H-01", "H-05", "H-20"], title: "Đổi bài – bottom sheet (v2)", uc: "PLAN-10", p: "m", appbar: { title: "Ngày 2 · Thân dưới" }, body: [EX2("Squat với tạ đòn", "Gánh tạ đòn sau vai", "4 hiệp × 8–10 lần", "done"), EX2("Romanian deadlift", "Gập hông giữ thẳng chân với tạ đòn", "3 hiệp × 10 lần", "current")],
    overlay: { type: "sheet", blocks: [
      H2("Đổi bài tập"), TM("Thay cho: Romanian deadlift · cùng nhóm Đùi sau, Mông"),
      OPTS([["Hip hinge với tạ đơn", "Gập hông với hai tạ đơn", "Tạ đơn · khi khu tạ đòn đang bận"], ["Máy gập chân nằm", "Nằm sấp, móc gót kéo đệm", "Máy · dễ giữ tư thế"], ["Good morning", "Gập người với tạ đòn nhẹ trên vai", "Tạ đòn nhẹ · tập trung kỹ thuật"]], 0, { to: "MB-11sv2" }),
      TM("Lý do đổi (không bắt buộc)"), CHIPS(["Máy đang bận", "Thiết bị hỏng", "Thấy không thoải mái"], [0]),
      TM("Số hiệp, số lần và thời gian nghỉ được giữ nguyên."),
      BTN("Đổi sang bài này", "p", { to: "MB-11sv2" }),
    ] }, change: ["Mỗi lựa chọn có ảnh động tác, tên tiếng Việt và nút “Xem cách tập” (video theo UC-PLAN-10 bước 3)", "Thêm lý do đổi dạng chip, không bắt buộc (UC-PLAN-10 bước 4); “Thiết bị hỏng” được báo cho lễ tân", "Vẫn chỉ 3 lựa chọn, lựa chọn đầu chọn sẵn → 2 chạm như v1"] },
  { id: "MB-11sv2", base: "MB-11s", fix: ["H-02", "H-04"], title: "Sau khi đổi bài (v2)", uc: "PLAN-10 (A1)", p: "m", appbar: { title: "Ngày 2 · Thân dưới", back: "MB-05", action: "info" }, sticky: BTN("Tiếp tục bài 2", "p", { to: "MB-12" }), body: [
    CARD([ROW([COL([TM("TIẾN ĐỘ"), NUM("1/5 bài")]), COL([TM("THỜI GIAN"), NUM("13:05")]), COL([TM("ƯỚC TÍNH"), NUM("45′")])], { justify: "SPACE_BETWEEN" }), PROG(20, "", "")]),
    EX2("Squat với tạ đòn", "Gánh tạ đòn sau vai", "4 hiệp × 8–10 lần", "done"),
    EX2("Hip hinge với tạ đơn", "Gập hông với hai tạ đơn", "3 hiệp × 10 lần · Nghỉ 90 giây", "swapped", { from: "Romanian deadlift", restoreTo: "MB-11v2" }),
    EX2("Bulgarian split squat", "Chùng chân một bên, chân sau gác ghế", "3 hiệp × 10 lần mỗi chân", "todo"),
  ], overlay: { type: "toast", kind: "Success", text: "Đã đổi sang Hip hinge với tạ đơn.", action: "Hoàn tác", pos: "top", to: "MB-11v2" },
    change: ["Toast hiện phía trên, có nút “Hoàn tác” trong 5 giây", "Thẻ bài đã đổi có nút “Khôi phục bài gốc” cho tới khi ghi hiệp đầu tiên (UC-PLAN-10 A1)", "Nút chính ghim đáy, không bị che"] },
  { id: "MB-13e", base: null, fix: ["H-22"], title: "Không có bài thay thế (mới)", uc: "PLAN-10 (2a)", p: "m", appbar: { title: "Ngày 2 · Thân dưới" }, body: [EX2("Romanian deadlift", "Gập hông giữ thẳng chân với tạ đòn", "3 hiệp × 10 lần", "current")],
    overlay: { type: "sheet", blocks: [
      H2("Chưa có bài thay thế phù hợp"), T("Các bài cùng nhóm Đùi sau, Mông đều cần thiết bị đang bận hoặc vượt mức va đập phù hợp với bạn."),
      BTN("Bỏ qua bài này hôm nay", "p", { to: "MB-11v2" }), BTN("Chờ máy và tập sau", "s", { to: "MB-11v2" }), TM("Bỏ qua 1 bài không ảnh hưởng chuỗi tuần tập của bạn."),
    ] }, change: ["Thiết kế trường hợp 2a của UC-PLAN-10: cho phép bỏ qua bài, nói rõ không ảnh hưởng chuỗi tuần tập"] },
  { id: "MB-11f", base: null, fix: ["H-14"], title: "Buổi tập đầu tiên (mới)", uc: "PLAN-08 (G-UX2)", p: "m", appbar: { title: "Buổi 1 · Toàn thân A", back: "MB-05", action: "info" }, sticky: BTN("Bắt đầu khởi động", "p"), body: [
    CARD([ROW([ICON("sparkles"), TB("Buổi đầu tiên của bạn")]), T("Hôm nay mục tiêu là làm quen máy và tư thế, chưa cần tập nặng."), ["check", "Khởi động 5 phút trên máy chạy hoặc xe đạp", false, {}], ["check", "Chọn mức tạ bạn nâng được 12–15 lần thoải mái", false, {}], ["check", "Nhờ PT trực sàn xem tư thế ở bài đầu tiên – miễn phí", false, {}]], { tint: "brand" }),
    EX2("Goblet squat", "Ngồi xổm ôm tạ đơn trước ngực", "3 hiệp × 12 lần · Nghỉ 60 giây", "todo"),
    EX2("Máy kéo xô", "Kéo thanh xuống trước ngực", "3 hiệp × 12 lần · Nghỉ 60 giây", "todo"),
    EX2("Máy đẩy ngực", "Đẩy tay cầm ra trước", "3 hiệp × 12 lần · Nghỉ 60 giây", "todo"),
  ], change: ["Thẻ hướng dẫn buổi đầu (G-UX2) với 3 việc cụ thể, đặc biệt cho persona P1 e ngại phòng gym", "Nút chính là “Bắt đầu khởi động”, không ném người mới thẳng vào bài nặng"] },
  { id: "MB-07v2", base: "MB-07", fix: ["H-08"], title: "Chọn kiểu lịch tập (v2)", uc: "PLAN-03", p: "m", appbar: { title: "Chọn kiểu lịch tập", back: "MB-06" }, body: [
    T("Có 2 kiểu lịch phù hợp với 3 buổi/tuần. Chọn kiểu bạn thấy dễ theo."),
    CARD([ROW([TB("Toàn thân × 3"), BADGE("Đề xuất cho người mới")], { justify: "SPACE_BETWEEN" }), TM("Mỗi buổi tập cả tay, chân, lưng – lỡ 1 buổi vẫn đủ nhóm cơ trong tuần."), ROW([TM("T2 · T4 · T6"), TM("~45 phút")], { justify: "SPACE_BETWEEN" })], { selected: true }),
    CARD([TB("Trên – Dưới"), TM("Xen kẽ buổi thân trên và buổi thân dưới – tập sâu hơn từng vùng, hợp khi đã quen máy."), ROW([TM("T2 · T4 · T6"), TM("~45 phút")], { justify: "SPACE_BETWEEN" })]),
    CARD([ROW([ICON("info"), TB("Chưa chắc nên chọn kiểu nào?")]), T("Chọn “Toàn thân” nếu bạn mới tập hoặc lịch hay thay đổi. Bạn có thể đổi kiểu lịch bất cứ lúc nào trong Hồ sơ tập luyện.")], { tint: "info" }),
    BTN("Tạo kế hoạch", "p", { to: "MB-08" }),
  ], change: ["Mỗi kiểu lịch có 1 câu giải thích theo lợi ích, không dùng thuật ngữ “split”", "Khối “Chưa chắc nên chọn kiểu nào?” trả lời ngay câu hỏi của người mới và nói rõ có thể đổi lại"] },
  { id: "MB-21v2", base: "MB-21", fix: ["H-07"], title: "Đang xác nhận thanh toán (v2)", uc: "PAY-01 (IPN)", p: "m", status: true, body: [
    SP(150), SPIN("Đang xác nhận thanh toán…"),
    T("Thường mất dưới 1 phút. Bạn có thể rời màn hình – trạng thái sẽ hiện ở Trang chủ và chúng tôi gửi thông báo khi xong.", { align: "center" }),
    CARD([ROW([TM("Mã giao dịch"), TB("GD-20261216-0148")], { justify: "SPACE_BETWEEN" }), ROW([TM("Số tiền"), TB("1.350.000đ")], { justify: "SPACE_BETWEEN" })]),
    NOTE("Đừng thanh toán lại trong lúc chờ để tránh bị trừ tiền hai lần."),
    SP(40), BTN("Về Trang chủ", "s", { to: "MB-05p" }),
  ], change: ["“Về Trang chủ” đưa về Trang chủ thật (v1 nhảy nhầm sang màn thành công)", "Nói rõ trạng thái sẽ hiện ở đâu và cảnh báo không thanh toán lại"] },
  { id: "MB-05p", base: "MB-05", fix: ["H-07"], title: "Trang chủ khi thanh toán đang xác nhận (mới)", uc: "PAY-01, PKG-04", p: "m", nav: "Home", appbar: { title: "Chào buổi sáng, Hà", sub: "Thứ Tư, 16/12", action: "bell", root: true }, body: [
    ["callout", "Đang xác nhận thanh toán gói 3 tháng (1.350.000đ). Bạn không cần làm gì thêm.", { tone: "warn", action: "Xem", to: "MB-22" }],
    CARD([TM("BUỔI HÔM NAY"), H2("Ngày 2 · Thân dưới"), T("5 bài · khoảng 45 phút"), BTN("Bắt đầu buổi tập", "p", { to: "MB-11v2" })]),
    ROW([CARD([TM("CHUỖI TUẦN TẬP"), NUM("3 tuần"), TM("2/3 buổi tuần này")], { grow: true }), CARD([TM("CÂN NẶNG"), NUM("62,4 kg"), TM("−0,8 kg so với lần trước")], { grow: true })]),
    CARD([ROW([TB("Gói 3 tháng"), BADGE("Còn 5 ngày")], { justify: "SPACE_BETWEEN" }), PROG(94, "Đã dùng 85/90 ngày", ""), TM("Gói mới bắt đầu ngay khi thanh toán được xác nhận")]),
  ], change: ["Dải trạng thái “Đang xác nhận thanh toán” trên Trang chủ cho tới khi có IPN – người dùng không thanh toán lại", "Nút “Gia hạn gói” tạm ẩn trong lúc chờ"] },
  { id: "MB-11Lv2", base: "MB-11L", fix: ["H-06"], title: "Buổi có PT – khoá đổi bài (v2)", uc: "PLAN-10 (1b)", p: "m", appbar: { title: "Ngày 2 · Thân dưới", back: "MB-05", action: "info" }, body: [
    ["callout", "Buổi này có PT Minh hướng dẫn. Liên hệ PT để điều chỉnh bài nếu máy bận hoặc bạn thấy không thoải mái.", { tone: "info", action: "Nhắn PT" }],
    EX2("Squat với tạ đòn", "Gánh tạ đòn sau vai", "4 hiệp × 8–10 lần", "done"),
    EX2("Romanian deadlift", "Gập hông giữ thẳng chân với tạ đòn", "3 hiệp × 10 lần · Nghỉ 90 giây", "locked"),
    EX2("Bulgarian split squat", "Chùng chân một bên, chân sau gác ghế", "3 hiệp × 10 lần mỗi chân", "todo"),
    BTN("Tiếp tục bài 2", "p", { to: "MB-12" }),
  ], change: ["Câu chữ khớp đặc tả UC-PLAN-10 (1b): “Liên hệ PT để điều chỉnh”", "Thêm nút “Nhắn PT” ngay trong thông báo"] },
  { id: "MB-25v2", base: "MB-25", fix: ["H-17"], title: "Thông báo – nhắc nhở 3 mức (v2)", uc: "PLAN-12, NOTI-06/07", p: "m", appbar: { title: "Thông báo", back: "MB-05" }, body: [
    TABS(["Tất cả", "Lịch tập", "Gói tập"], 1),
    CARD([ROW([BADGE("Mức 1 · lịch đã dời"), TM("Hôm qua")], { justify: "SPACE_BETWEEN" }), TB("Buổi thứ Năm đã dời sang thứ Bảy"), T("Bạn chưa tập hôm qua nên lịch tuần đã được sắp lại. Không sao, cứ tiếp tục nhé."), BTN("Xem lịch tuần mới", "g", { to: "MB-10" })]),
    CARD([ROW([BADGE("Mức 2 · gợi ý lịch mới"), TM("3 ngày trước")], { justify: "SPACE_BETWEEN" }), TB("Tuần này có vẻ bận rộn?"), T("Thử lịch 2 buổi/tuần, mỗi buổi 30 phút cho đến khi ổn định. Bạn có thể quay lại lịch cũ bất cứ lúc nào."), ROW([BTN("Xem lịch gợi ý", "s", { grow: true, to: "MB-37" }), BTN("Giữ lịch cũ", "g", { grow: true })])]),
    CARD([ROW([BADGE("Mức 3 · bắt đầu lại"), TM("05/12")], { justify: "SPACE_BETWEEN" }), TB("Đã một tuần chưa gặp bạn ở phòng tập"), T("Bắt đầu lại nhẹ nhàng với kế hoạch mới 30 phút/buổi nhé? Mọi tiến bộ trước đó vẫn được giữ."), BTN("Tạo kế hoạch mới", "p", { to: "MB-06" })]),
  ], change: ["Đủ 3 mức nhắc nhở của UC-PLAN-12 (v1 thiếu mức 2)", "Mỗi mức có 1 hành động cụ thể, câu chữ không trách, không nêu số ngày vắng ở tiêu đề"] },
  { id: "AD-02v2", base: "AD-02", fix: ["H-11"], title: "Danh sách hội viên (v2)", uc: "ADM-01, NOTI", p: "w", menu: "ad", active: "Hội viên", pageTitle: "Hội viên", action: "+ Thêm hội viên", body: [
    ROW([INPUT("", "Tìm theo tên, SĐT…", "", { w: 360 }), CHIPS(["Tất cả", "Đang hoạt động", "Sắp hết hạn", "Vắng ≥ 7 ngày", "Bảo lưu"], [3])], { justify: "SPACE_BETWEEN" }),
    CARD([ROW([TB("Đã chọn 2 hội viên"), ROW([BTN("Gửi lời nhắc", "p"), BTN("Giao cho PT gọi điện", "s"), BTN("Bỏ chọn", "g")], { gap: 12 })], { justify: "SPACE_BETWEEN" })], { tint: "brand" }),
    TABLE(["Hội viên", "Gói tập", "Trạng thái", "Hết hạn", "Lần tập gần nhất", ""], [["Ngô Bình", "1 tháng", "Đã hết hạn", "01/12/2026", "18 ngày trước", "→"], ["Lê Văn Nam", "6 tháng", "Đang hoạt động", "02/04/2027", "21 ngày trước", "→"], ["Đỗ Mai", "1 tháng", "Còn 14 ngày", "30/12/2026", "15 ngày trước", "→"], ["Trần Đức Huy", "12 tháng", "Bảo lưu", "—", "40 ngày trước", "→"], ["Võ Khang", "3 tháng", "Còn 5 ngày", "21/12/2026", "9 ngày trước", "→"]], { check: true, checked: [0, 1], to: "AD-03" }),
  ], change: ["Cột chọn + thanh hành động hàng loạt: gửi lời nhắc (dùng mẫu mức 3) hoặc giao PT gọi điện – phục vụ G-UX1 giữ chân hội viên"] },
  { id: "AD-05v2", base: "AD-05", fix: ["H-10"], title: "Thu tiền tại quầy – xác nhận (v2)", uc: "PAY-04, NFR-05", p: "w", menu: "ad", active: "Thu tiền tại quầy", pageTitle: "Thu tiền tại quầy", body: JSON.parse(JSON.stringify(HS["AD-05"].body)),
    overlay: { type: "modal", blocks: [
      H2("Xác nhận đã thu 1.500.000đ?"),
      CARD([ROW([TM("Hội viên"), TB("Ngô Bình · 0987 654 321")], { justify: "SPACE_BETWEEN" }), ROW([TM("Gói"), TB("3 tháng · 16/12/2026 → 16/03/2027")], { justify: "SPACE_BETWEEN" }), ROW([TM("Hình thức"), TB("Tiền mặt")], { justify: "SPACE_BETWEEN" })]),
      TM("Gói được kích hoạt ngay. Có thể huỷ trong 10 phút; mọi thao tác thu tiền được ghi nhật ký."),
      ROW([BTN("Kiểm tra lại", "s", { grow: true }), BTN("Đã thu, kích hoạt gói", "p", { grow: true })]),
    ] }, change: ["Bước xác nhận tóm tắt số tiền, hội viên, gói, hình thức trước khi kích hoạt", "Cho huỷ trong 10 phút và nói rõ có ghi nhật ký (NFR-05)"] },
];
const V2S = {}; for (const v of V2) V2S[v.id] = v;
const FINDINGS = [
  ["H-01", "MB-13", "Nhận biết thay vì nhớ lại (6) · Khớp thực tế (2)", "Bài thay thế chỉ có tên tiếng Anh và 1 dòng mô tả, không ảnh/video – người mới (P1) không biết bài nào phù hợp. Đặc tả UC-PLAN-10 bước 3 yêu cầu kèm video hướng dẫn.", 3, "Ảnh động tác, tên tiếng Việt, nút “Xem cách tập”", "v2: MB-13v2"],
  ["H-02", "MB-11s", "Quyền kiểm soát và tự do (3)", "Đổi nhầm bài không có cách hoàn tác; đặc tả có luồng A1 “Khôi phục bài gốc” nhưng v1 chưa thiết kế.", 3, "Toast có “Hoàn tác”; thẻ đã đổi có “Khôi phục bài gốc” tới khi ghi hiệp đầu", "v2: MB-11sv2"],
  ["H-03", "MB-11", "Nhận biết thay vì nhớ lại (6)", "Nút đổi bài chỉ là icon ⇄ không chữ; người dùng lần đầu khó đoán là “đổi bài” (rủi ro first-click).", 3, "Nút dạng “⇄ Đổi bài” có chữ, ngay dưới tên bài đang tập", "v2: MB-11v2"],
  ["H-07", "MB-21 → Trang chủ", "Hiển thị trạng thái hệ thống (1)", "Khi chờ IPN, nút “Về Trang chủ” trong prototype nhảy sang màn thành công; Trang chủ không cho biết đang có giao dịch chờ → người dùng có thể thanh toán lại.", 3, "Sửa liên kết; dải trạng thái “Đang xác nhận thanh toán” trên Trang chủ; cảnh báo không thanh toán lại", "v2: MB-21v2, MB-05p"],
  ["H-10", "AD-05", "Phòng ngừa lỗi (5)", "“Xác nhận đã thu tiền” kích hoạt gói ngay, không bước rà soát – nhập nhầm gói/số tiền ảnh hưởng doanh thu và đối soát.", 3, "Hộp thoại xác nhận tóm tắt; cho huỷ 10 phút; ghi nhật ký", "v2: AD-05v2"],
  ["H-04", "MB-11s", "Thẩm mỹ tối giản (8)", "Toast nằm đáy che nút “Tiếp tục bài 2” khi danh sách dài.", 2, "Toast lên trên; nút chính ghim đáy", "v2: MB-11sv2"],
  ["H-05", "MB-13", "Linh hoạt (7) · đặc tả", "Không có lý do đổi (đặc tả bước 4, không bắt buộc) → mất tín hiệu “thiết bị hỏng” cho lễ tân.", 2, "Chip lý do tuỳ chọn", "v2: MB-13v2"],
  ["H-08", "MB-07", "Trợ giúp (10) · Khớp thực tế (2)", "Người mới không phân biệt “Toàn thân × 3” và “Trên – Dưới”.", 2, "Giải thích theo lợi ích + khối “Chưa chắc nên chọn kiểu nào?”", "v2: MB-07v2"],
  ["H-09", "MB-09", "Quyền kiểm soát (3)", "“Tạo lại” bỏ kế hoạch vừa sinh mà không hỏi người dùng muốn đổi gì.", 2, "Mở sheet “Bạn muốn thay đổi điều gì?” (thời lượng, số buổi, kiểu lịch); giữ bản cũ để so sánh", "Tồn đọng"],
  ["H-11", "AD-02", "Linh hoạt và hiệu quả (7)", "Lọc được hội viên vắng nhưng phải liên hệ từng người – công việc giữ chân (G-UX1) chậm.", 2, "Chọn nhiều + gửi lời nhắc / giao PT gọi điện", "v2: AD-02v2"],
  ["H-13", "KS-04", "Giúp nhận biết và khắc phục lỗi (9)", "Một màn “gói không hợp lệ” cho nhiều lý do (bảo lưu, chưa đến ngày hiệu lực, chờ thanh toán, đã check-in).", 2, "Câu chữ riêng từng lý do (Bảng 4.2)", "Sửa bằng UX writing"],
  ["H-14", "MB-11 (buổi 1)", "Trợ giúp (10) · G-UX2", "Buổi đầu tiên giống mọi buổi khác – người mới không biết khởi động, chọn mức tạ, nhờ ai.", 2, "Thẻ hướng dẫn buổi đầu", "v2: MB-11f"],
  ["H-17", "MB-10, MB-25", "Khớp thực tế (2) · đặc tả UC-PLAN-12", "Mới có câu chữ cho nhắc mức 1 và 3; thiếu mức 2 (bỏ lỡ ≥ 2 buổi, đề xuất lịch mới).", 2, "Đủ 3 mức, mỗi mức 1 hành động", "v2: MB-25v2"],
  ["H-20", "MB-11, MB-12", "Khớp thực tế (2)", "Tên bài chỉ bằng tiếng Anh (Romanian deadlift, Hip thrust…).", 2, "Thêm tên tiếng Việt mô tả động tác", "v2: MB-11v2"],
  ["H-22", "MB-13", "Giúp khắc phục lỗi (9) · đặc tả 2a", "Chưa thiết kế trường hợp không có bài thay thế phù hợp.", 2, "Cho bỏ qua bài, nói rõ không ảnh hưởng chuỗi tuần tập", "v2: MB-13e"],
  ["H-06", "MB-11L", "Nhất quán (4) · đặc tả 1b", "Câu chữ khác đặc tả “Liên hệ PT để điều chỉnh”, không có nút liên hệ.", 1, "Sửa câu chữ, thêm “Nhắn PT”", "v2: MB-11Lv2"],
  ["H-12", "Sidebar Admin", "Nhất quán (4)", "Cùng icon thẻ cho “Thu tiền tại quầy” và “Gói tập”; cùng icon người cho “Huấn luyện viên” và “Tài khoản”.", 1, "Bổ sung icon gói, ví tiền vào Design System", "Tồn đọng"],
  ["H-15", "Badge", "Nhất quán (4)", "Badge “Đề xuất/Phổ biến” trông gần giống badge trạng thái.", 1, "Đổi sang nhãn dạng chữ cam không nền", "Tồn đọng"],
  ["H-16", "MB-11", "Hiển thị trạng thái (1)", "Đồng hồ nghỉ giữa hiệp chỉ ở màn chi tiết bài; quay lại danh sách thì mất.", 1, "Thanh đồng hồ nghỉ nổi ở MB-11", "Tồn đọng"],
  ["H-18", "MB-09", "Thẩm mỹ (8) · NFR-04", "Dòng miễn trừ trên màn kết quả cỡ 12 px, dễ bị lướt qua (modal lần đầu bù lại).", 1, "Tăng lên Body/M kèm icon", "Tồn đọng"],
  ["H-19", "Toàn bộ", "Khả năng tiếp cận", "Nút chỉ có icon (chuông, thông tin, quay lại) cần nhãn cho trình đọc màn hình.", 1, "Ghi nhãn trợ năng trong tài liệu bàn giao", "Tồn đọng"],
  ["H-21", "MB-20", "Phòng ngừa lỗi (5)", "Chưa có câu chữ cho mã khuyến mãi sai/hết hạn.", 1, "“Mã NAMMOI đã hết hạn ngày 15/12. Giá giữ nguyên 1.500.000đ.”", "Sửa bằng UX writing"],
  ["H-23", "MB-09b", "Phòng ngừa lỗi (5) · NFR-04", "Ô “Tôi đã đọc và hiểu lưu ý này” được đánh dấu sẵn – người dùng bấm Áp dụng mà không thực sự xác nhận đã đọc.", 2, "Để trống mặc định; nút “Áp dụng kế hoạch” chỉ bật khi đã đánh dấu", "Tồn đọng (sửa nhanh)"],
];

// =====================================================================
// 6 USER FLOW CHÍNH (nạp sau spec.js, spec_hifi.js, spec_full.js, spec_v2.js)
// Màn trong flow là bản sao độc lập: sửa ở đây không ảnh hưởng các section "UI · …"
// =====================================================================
const ALLS = {}; for (const s of HSCREENS.concat(V2)) ALLS[s.id] = s;
const cp = (id, over) => Object.assign(JSON.parse(JSON.stringify(ALLS[id])), over || {});
const deep = (x, pred) => { if (!Array.isArray(x)) return null; if (typeof x[0] === "string" && pred(x)) return x; for (const y of x) { const r = deep(y, pred); if (r) return r; } return null; };
const setTo = (s, label, to) => { const b = deep([s.overlay && s.overlay.blocks ? s.overlay.blocks : [], s.body], (x) => x[0] === "btn" && x[1] === label); if (!b) throw new Error(s.id + ": không thấy nút " + label); optOf(b).to = to; };
const NEW = {}; const addNew = (s) => { s.isNew = true; NEW[s.id] = s; return s; };

// --- Sửa nút cụt trên bản sao ---
const F = {};
F["MB-21v2"] = cp("MB-21v2", { auto: { to: "MB-22", t: 4 } });
F["MB-11Lv2"] = cp("MB-11Lv2"); optOf(F["MB-11Lv2"].body[0]).to = "MB-30";
F["TP-02"] = cp("TP-02"); setTo(F["TP-02"], "Duyệt và gửi", "TP-01s"); setTo(F["TP-02"], "Trả lại để chỉnh", "TP-02r");

// MB-20 đang ở trạng thái đã áp mã → hiện mã đã nhập, bỏ nút “Áp dụng”
F["MB-20"] = cp("MB-20"); { const r = deep(F["MB-20"].body, (x) => x[0] === "row" && Array.isArray(x[1]) && x[1].some((y) => y[0] === "btn" && y[1] === "Áp dụng")); r[1] = r[1].filter((y) => y[0] !== "btn"); r[1][0][2] = "NAMMOI"; }

// --- Màn mới: kịch bản lỗi ---
addNew(cp("MB-08", { id: "MB-08r", title: "Đang tạo kế hoạch (kịch bản lỗi)", auto: { to: "MB-08x", t: 2.5 } }));
{ const s = addNew(cp("MB-11v2", { id: "MB-11x", title: "Buổi tập – bài không có bài thay thế" })); const b = deep(s.body, (x) => x[0] === "ex2" && x[4] === "current"); optOf(b).swapTo = "MB-13e"; }
{ const s = addNew(Object.assign(JSON.parse(JSON.stringify(F["MB-20"])), { id: "MB-20x", title: "Thanh toán (kịch bản lỗi)" })); setTo(s, "Thanh toán 1.350.000đ", "MB-21x"); }
addNew(cp("MB-21v2", { id: "MB-21x", title: "Đang xác nhận (kịch bản lỗi)", auto: { to: "MB-22b", t: 2.5 } }));

// --- Màn mới: lịch sau khi áp dụng kế hoạch AI ---
{ const s = addNew(cp("MB-10", { id: "MB-10s", title: "Lịch tập với kế hoạch mới", uc: "PLAN-03, PLAN-08" })); s.body = [
  TABS(["Tuần này", "Tuần sau"], 1, {}), H3("Kế hoạch mới bắt đầu thứ Hai, 21/12"),
  LIST([["T2, 21/12 · Toàn thân A", "5 bài · 44 phút", ""], ["T4, 23/12 · Toàn thân B", "5 bài · 45 phút", ""], ["T6, 25/12 · Toàn thân C", "6 bài · 43 phút", ""]]),
  NOTE("Các buổi còn lại của tuần này vẫn theo kế hoạch cũ."),
  CARD([ROW([ICON("sparkles"), COL([TB("Kế hoạch của tôi"), TM("Toàn thân × 3 · Giảm mỡ")], { grow: true }), ICON("chevron-right")])], { to: "MB-38" }),
]; s.overlay = { type: "toast", kind: "Success", text: "Đã áp dụng kế hoạch mới." }; }

// --- Màn mới: PT duyệt / trả lại ---
const restPlans = [["Nguyễn Thu Hà", "Giảm mỡ", "Toàn thân × 3", "15/12 21:40", "—", "Xem →"], ["Võ Khang", "Sức bền", "Toàn thân × 2", "15/12 19:05", "Ghi chú chấn thương", "Xem →"]];
const queue = (id, title, chips, text) => addNew({ id, title, uc: "PLAN-07", p: "w", menu: "tp", active: ALLS["TP-01"].active, pageTitle: ALLS["TP-01"].pageTitle, body: [
  ROW([CHIPS(chips, [0]), INPUT("", "Tìm học viên…", "", { w: 320 })], { justify: "SPACE_BETWEEN" }),
  TABLE(["Học viên", "Mục tiêu", "Kiểu lịch", "Gửi lúc", "Cảnh báo", ""], restPlans, { to: "TP-02" }),
], overlay: { type: "toast", text } });
queue("TP-01s", "Đã duyệt kế hoạch", ["Chờ duyệt (2)", "Đã duyệt", "Đã trả lại"], "Đã duyệt kế hoạch và báo cho Phạm An.");
queue("TP-01r", "Đã trả lại kế hoạch", ["Chờ duyệt (2)", "Đã duyệt", "Đã trả lại (1)"], "Đã trả lại kế hoạch cho Phạm An kèm lý do.");
{ const s = addNew(cp("TP-02", { id: "TP-02r", title: "Trả lại để chỉnh – nhập lý do" })); s.overlay = { type: "modal", blocks: [
  H2("Trả lại kế hoạch của Phạm An?"), T("Kế hoạch này sẽ không được áp dụng. Phạm An nhận được lý do và có thể tạo lại kế hoạch."),
  H3("Lý do"), CHIPS(["Chỉ số đã cũ", "Quá sức", "Không hợp chấn thương", "Khác"], [0]),
  INPUT("Lời nhắn cho học viên", "Em đo lại InBody giúp anh rồi tạo lại kế hoạch nhé."),
  ROW([BTN("Quay lại", "s", { grow: true, to: "TP-02" }), BTN("Trả lại kế hoạch", "p", { grow: true, to: "TP-01r" })]),
] }; }

// --- Flow 5: động viên hội viên vắng lâu ---
const ABS_H = ["Hội viên", "Gói tập", "Trạng thái", "Lần tập gần nhất", "PT phụ trách", "Tin động viên gần nhất"];
const absRows = (nam, mai) => [["Lê Văn Nam", "6 tháng", "Đang hoạt động", "21 ngày trước", "Lê Quang Minh", nam], ["Đỗ Mai", "1 tháng", "Còn 14 ngày", "15 ngày trước", "Lê Quang Minh", mai], ["Hoàng Yến", "3 tháng", "Đang hoạt động", "17 ngày trước", "—", "3 ngày trước"], ["Ngô Bình", "1 tháng", "Đã hết hạn", "18 ngày trước", "—", "Chưa nhắn"], ["Trần Đức Huy", "12 tháng", "Bảo lưu", "40 ngày trước", "—", "—"]];
const absList = (id, title, checked, nam, mai, to, extra) => addNew(Object.assign({ id, title, uc: "ADM-01, NOTI-02", p: "w", menu: "ad", active: "Hội viên", pageTitle: "Hội viên vắng lâu", back: "AD-01", body: [
  ROW([INPUT("", "Tìm theo tên, SĐT…", "", { w: 320 }), CHIPS(["Vắng ≥ 7 ngày", "Vắng ≥ 14 ngày (27)", "Vắng ≥ 30 ngày"], [1])], { justify: "SPACE_BETWEEN" }),
  ...(checked.length ? [CARD([ROW([TB("Đã chọn " + checked.length + " hội viên"), BTN("Nhắn tin động viên", "p", { to })], { justify: "SPACE_BETWEEN" })], { tint: "brand" })] : [ROW([TM("Ứng dụng đã tự nhắc các hội viên này khi vắng đủ 7 ngày."), BTN("Xem kết quả", "s", { to: "AD-25r" })], { justify: "SPACE_BETWEEN" })]),
  TABLE(ABS_H, absRows(nam, mai), { check: true, checked }),
  TM("Hội viên đang bảo lưu không nhận tin động viên."),
] }, extra || {}));
absList("AD-02m", "Hội viên vắng lâu – chọn người nhận", [0, 1], "Chưa nhắn", "Chưa nhắn", "AD-25");
absList("AD-02x", "Chọn trúng người vừa được nhắn", [0, 1, 2], "Chưa nhắn", "Chưa nhắn", "AD-02w");
absList("AD-02w", "Cảnh báo nhắn quá dày", [0, 1, 2], "Chưa nhắn", "Chưa nhắn", null, { overlay: { type: "modal", blocks: [
  H2("Hoàng Yến vừa được nhắn 3 ngày trước"), T("Mỗi hội viên nhận tối đa 1 tin động viên mỗi tuần để không thấy bị làm phiền. Có thể nhắn lại Hoàng Yến từ 20/12."),
  ROW([BTN("Chọn lại", "s", { grow: true, to: "AD-02m" }), BTN("Nhắn 2 người còn lại", "p", { grow: true, to: "AD-25" })]) ] } });
absList("AD-25s", "Đã gửi tin động viên", [], "Hôm nay", "Hôm nay", null, { overlay: { type: "toast", text: "Đã gửi tin động viên tới 2 hội viên." } });
const CHEER = (n) => "Chào " + n + ", lâu rồi phòng tập chưa gặp bạn. Khi nào sẵn sàng, bạn ghé tập một buổi nhẹ 30 phút nhé. Kế hoạch và chỉ số của bạn vẫn được lưu.";
addNew({ id: "AD-25", title: "Soạn tin động viên", uc: "NOTI-02", p: "w", menu: "ad", active: "Hội viên", pageTitle: "Nhắn tin động viên", back: "AD-02m", body: [COLS([
  [H3("Gửi tới 2 hội viên"), CHIPS(["Lê Văn Nam", "Đỗ Mai"], [0, 1]),
    H3("Chọn mẫu tin"), RADIO([["Mời tập lại nhẹ nhàng", "Kèm nút chọn buổi 30 phút"], ["Hỏi thăm", "Không kèm lời mời, chỉ hỏi bạn có ổn không"], ["Nhắc lại tiến bộ", "Kèm kết quả tốt nhất đã đạt được"]], 0),
    H3("Nội dung"), CARD([T("Chào {tên}, lâu rồi phòng tập chưa gặp bạn. Khi nào sẵn sàng, bạn ghé tập một buổi nhẹ 30 phút nhé. Kế hoạch và chỉ số của bạn vẫn được lưu.")]),
    NOTE("Tin không nhắc số ngày vắng, để hội viên không thấy bị trách."),
    CHECK("Tự động gửi mẫu này khi hội viên vắng đủ 14 ngày", false),
    ROW([BTN("Huỷ", "s", { to: "AD-02m" }), BTN("Gửi cho 2 hội viên", "p", { to: "AD-25s" })], { justify: "MAX" })],
  [CARD([TM("XEM TRƯỚC TRÊN ĐIỆN THOẠI"), CARD([ROW([ICON("message"), TB("SBL Fitness nhắn bạn")]), T(CHEER("Nam"))], { tint: "brand" }), TM("Nút kèm theo: Chọn buổi 30 phút · Để sau")])],
], { ratio: [3, 2] })] });
addNew({ id: "AD-25r", title: "Kết quả sau khi nhắn", uc: "NOTI-02, RPT-02", p: "w", menu: "ad", active: "Hội viên", pageTitle: "Kết quả tin động viên", back: "AD-25s", body: [
  KPIS([["Đã nhắn trong 30 ngày", "12", "hội viên"], ["Đã mở tin", "9", "trên 12"], ["Đã chọn buổi quay lại", "5", "trên 12"], ["Đã check-in lại", "4", "trên 12"]]),
  TABLE(["Hội viên", "Đã nhắn", "Phản hồi", "Check-in lại", "Việc tiếp theo"], [["Lê Văn Nam", "16/12", "Chọn buổi thứ Sáu 18/12", "18/12 · 18:05", "—"], ["Đỗ Mai", "16/12", "Đã mở, chưa trả lời", "—", "Nhờ PT Minh gọi hỏi thăm"], ["Hoàng Yến", "13/12", "Chọn “Để sau”", "—", "Không nhắn trước 27/12"]]),
  NOTE("Người đã nhắn mà chưa quay lại: nhờ PT hỏi thăm trực tiếp thay vì gửi thêm tin.") ] });
// phía hội viên
{ const s = addNew(cp("MB-05", { id: "MB-05n", title: "Trang chủ – nhận tin động viên", uc: "NOTI-01" })); s.appbar = JSON.parse(JSON.stringify(s.appbar).replace(/, Hà/g, ", Nam")); s.body = [
  CARD([ROW([ICON("message"), TB("SBL Fitness nhắn bạn")]), T(CHEER("Nam")), ROW([BTN("Chọn buổi 30 phút", "p", { grow: true, to: "MB-40" }), BTN("Để sau", "g", { to: "MB-05l" })])], { tint: "brand" }),
  CARD([TM("KẾ HOẠCH CỦA BẠN"), H2("Toàn thân × 2"), T("Đang tạm dừng · Có thể tiếp tục bất cứ lúc nào")]),
  CARD([ROW([TB("Gói 6 tháng"), BADGE("Đang hoạt động")], { justify: "SPACE_BETWEEN" }), TM("Hết hạn 02/04/2027")])]; }
{ const s = JSON.parse(JSON.stringify(NEW["MB-05n"])); s.id = "MB-05l"; s.title = "Trang chủ sau khi chọn “Để sau”"; s.body = [NOTE("Không sao, khi nào sẵn sàng bạn cứ quay lại. Phòng tập sẽ không nhắn thêm trong 2 tuần tới."), ...s.body.slice(1)]; addNew(s); }
addNew({ id: "MB-40", title: "Chọn buổi quay lại", uc: "PLAN-14", p: "m", appbar: { title: "Buổi quay lại", back: "MB-05n" }, sticky: BTN("Hẹn buổi này", "p", { to: "MB-40s" }), body: [
  H2("Bạn muốn tập lại hôm nào?"), RADIO([["Thứ Sáu, 18/12 · 18:00", "PT Minh có ở phòng tập"], ["Thứ Bảy, 19/12 · 09:00", "Phòng thường vắng"], ["Thứ Hai, 21/12 · 18:00", ""]], 0),
  CARD([TM("BUỔI NHẸ 30 PHÚT"), TB("Toàn thân rút gọn · 4 bài"), TM("Mức tạ gợi ý thấp hơn lần trước để cơ thể quen lại")]),
  TM("Bận đột xuất? Bạn dời buổi lúc nào cũng được.")] });
addNew({ id: "MB-40s", title: "Đã hẹn buổi quay lại", uc: "PLAN-14", p: "m", status: true, body: [SP(100), ICON("check", "", { big: true, align: "center" }), H1("Hẹn gặp bạn thứ Sáu!", { align: "center" }),
  T("18:00, 18/12 · Toàn thân rút gọn, 30 phút. Chúng tôi sẽ nhắc bạn trước 2 giờ.", { align: "center" }), SP(60), BTN("Xem lịch tập", "p", { to: "MB-10" })] });

// --- Flow 6: tập một buổi theo kế hoạch ---
const OV6 = {};
{ const s = OV6["MB-05"] = cp("MB-05"); deep(s.body, (x) => x[0] === "tm" && x[1] === "2/3 buổi tuần này")[1] = "1/3 buổi tuần này"; }
const DAY2 = [["Squat với tạ đòn", "Gánh tạ đòn sau vai", "4 hiệp × 8–10 lần"], ["Romanian deadlift", "Gập hông giữ thẳng chân với tạ đòn", "3 hiệp × 10 lần"], ["Bulgarian split squat", "Chùng chân, chân sau gác ghế", "3 hiệp × 10 lần mỗi chân"], ["Hip thrust", "Đẩy hông với lưng tựa ghế", "3 hiệp × 12 lần"], ["Calf raise", "Nhón gót với tạ đơn", "3 hiệp × 15 lần"]];
const day2 = (st) => DAY2.map((e) => EX2(e[0], e[1], e[2], st, {}));
const START1 = BTN("Bắt đầu bài 1", "p", { to: "MB-12a" });
addNew({ id: "MB-11a", title: "Buổi tập – trước khi bắt đầu", uc: "PLAN-08, CHK-01", p: "m", appbar: { title: "Ngày 2 · Thân dưới", back: "MB-05", action: "info" }, sticky: START1, body: [
  NOTE("Đã check-in lúc 09:38. Buổi này sẽ được tính chuyên cần."), ...day2("todo")] });
addNew({ id: "MB-11n", title: "Buổi tập – chưa check-in", uc: "PLAN-08, CHK-02", p: "m", appbar: { title: "Ngày 2 · Thân dưới", back: "MB-05", action: "info" }, sticky: JSON.parse(JSON.stringify(START1)), body: [
  ["callout", "Bạn chưa check-in. Buổi tập chỉ được tính chuyên cần khi có check-in.", { tone: "warn", action: "Check-in", to: "MB-23c" }], ...day2("todo")] });
addNew(cp("MB-23", { id: "MB-23c", title: "Check-in bằng mã QR", auto: { to: "MB-11a", t: 4 } }));
const setScreen = (id, title, n, rows, btn, to) => addNew({ id, title, uc: "PLAN-09, EXE-01", p: "m", appbar: { title: "Squat với tạ đòn", back: "MB-11a", action: "info" }, sticky: BTN(btn, "p", { to }), body: [
  IMG(150, "Video hướng dẫn tư thế"), ROW([H3("Hiệp " + n + "/4"), TM("Gợi ý: 40 kg × 8–10 lần")], { justify: "SPACE_BETWEEN" }),
  TABLE(["Hiệp", "Mức tạ (kg)", "Số lần", ""], rows),
  ROW([INPUT("Mức tạ", "40", "kg", { grow: true }), INPUT("Số lần", "10", "lần", { grow: true })]),
  TM("Đã điền sẵn theo gợi ý. Chỉ sửa khi bạn tập khác.")] });
setScreen("MB-12a", "Ghi hiệp 1 của bài 1", 1, [["1", "40", "—", "○"], ["2", "40", "—", "○"], ["3", "40", "—", "○"], ["4", "40", "—", "○"]], "Xong hiệp 1", "MB-12r");
addNew({ id: "MB-12r", title: "Nghỉ giữa hiệp", uc: "PLAN-09", p: "m", appbar: { title: "Squat với tạ đòn", back: "MB-12a" }, auto: { to: "MB-12b", t: 4 }, sticky: BTN("Bỏ qua, tập tiếp", "s", { to: "MB-12b" }), body: [
  SP(90), T("Nghỉ giữa hiệp", { align: "center" }), ROW([["kpitime", "00:58", {}]], { justify: "CENTER" }), PROG(66, "Còn 58 giây", "Tổng 90 giây"), CHIPS(["−15 giây", "+15 giây"], []), SP(12),
  CARD([TM("ĐÃ LƯU HIỆP 1"), TB("40 kg × 10 lần")]), CARD([TM("TIẾP THEO"), TB("Hiệp 2/4 · 40 kg × 8–10 lần")])] });
setScreen("MB-12b", "Hiệp cuối của bài 1", 4, [["1", "40", "10", "✓"], ["2", "40", "10", "✓"], ["3", "40", "10", "✓"], ["4", "40", "—", "○"]], "Xong bài 1", "MB-11v2");
{ const s = OV6["MB-12"] = cp("MB-12", { title: "Bài 2 – hiệp cuối" }); s.appbar.back = "MB-11v2"; const b = deep(s.body, (x) => x[0] === "btn" && x[1] === "Hoàn thành hiệp 3"); b[1] = "Xong bài 2"; optOf(b).to = "MB-11e"; const e = deep(s.body, (x) => x[0] === "btn" && x[1] === "Kết thúc buổi"); e[1] = "Kết thúc sớm"; optOf(e).to = "MB-12k"; }
addNew({ id: "MB-11e", title: "Đã xong 5/5 bài", uc: "PLAN-09", p: "m", appbar: { title: "Ngày 2 · Thân dưới", back: "MB-05", action: "info" }, sticky: BTN("Hoàn thành buổi tập", "p", { to: "MB-14" }), body: [PROG(100, "5/5 bài", "46 phút"), ...day2("done")] });
{ const s = addNew(Object.assign(JSON.parse(JSON.stringify(OV6["MB-12"])), { id: "MB-12k", title: "Kết thúc sớm – xác nhận" })); s.appbar = { title: "Romanian deadlift" }; s.overlay = { type: "modal", blocks: [
  H2("Kết thúc buổi tập sớm?"), T("Bạn đã xong 1/5 bài. Các hiệp đã ghi vẫn được lưu, và buổi này vẫn tính chuyên cần vì bạn đã check-in."),
  BTN("Tập tiếp", "p", { to: "MB-12" }), BTN("Kết thúc buổi", "g", { to: "MB-14e" })] }; }
const RATE = [H3("Buổi tập hôm nay thế nào?"), CHIPS(["Dễ", "Vừa sức", "Khó"], [1])];
const stats6 = () => ROW([CARD([TM("TUẦN NÀY"), NUM("2/3 buổi")], { grow: true }), CARD([TM("BUỔI TIẾP"), NUM("Thứ Bảy")], { grow: true })]);
OV6["MB-11v2"] = cp("MB-11v2"); deep(OV6["MB-11v2"].body, (x) => x[0] === "ex2" && x[1] === "Bulgarian split squat")[2] = "Chùng chân, chân sau gác ghế";
OV6["MB-14"] = cp("MB-14", { body: [SP(60), ICON("check", "", { big: true, align: "center" }), H1("Xong buổi 2 tuần này!", { align: "center" }), T("Bạn đã tập 46 phút, hoàn thành 5/5 bài.", { align: "center" }), stats6(),
  NOTE("Lần sau thử squat 42,5 kg: hôm nay bạn đã đủ 10 lần ở cả 4 hiệp."), ...RATE, SP(16), BTN("Về Trang chủ", "p", { to: "MB-05d" })] });
addNew(cp("MB-14", { id: "MB-14e", title: "Đã lưu buổi tập (kết thúc sớm)", body: [SP(60), ICON("check", "", { big: true, align: "center" }), H1("Đã lưu buổi tập", { align: "center" }), T("Bạn đã tập 22 phút, hoàn thành 1/5 bài. Tập được chừng nào tốt chừng đó.", { align: "center" }), stats6(),
  H3("Vì sao bạn dừng sớm? (không bắt buộc)"), CHIPS(["Hết giờ", "Quá sức", "Thấy đau", "Máy bận"], []), SP(16), BTN("Về Trang chủ", "p", { to: "MB-05d" })] }));
{ const s = addNew(cp("MB-05", { id: "MB-05d", title: "Trang chủ sau khi tập xong" })); s.body[0] = CARD([ROW([TM("BUỔI HÔM NAY"), BADGE("Hoàn thành")], { justify: "SPACE_BETWEEN" }), H2("Ngày 2 · Thân dưới"), T("Buổi tiếp theo: Thứ Bảy · Toàn thân C"), BTN("Xem lịch tập", "s", { to: "MB-10" })]); }

// ---------- Các flow chính ----------
// main/alt.items: [id màn, thao tác đi tới màn kế tiếp]
const MAIN_FLOWS = [
  { n: 1, actor: "Hội viên", title: "Tạo kế hoạch tập bằng AI", uc: "UC-PLAN-03", goal: "Có một kế hoạch tập vừa mục tiêu, vừa thời gian rảnh, và biết giới hạn của gợi ý AI.",
    alias: { "MB-07": "MB-07v2", "MB-10": "MB-10s" },
    main: [["MB-05", "Chạm “Chưa có kế hoạch tuần tới?”"], ["MB-06", "Chọn mục tiêu, số buổi → Tiếp tục"], ["MB-07v2", "Chọn kiểu lịch → Tạo kế hoạch"], ["MB-08", "Tự chuyển sau 2,5 giây"], ["MB-09", "Áp dụng kế hoạch"], ["MB-09b", "Đọc lưu ý → Áp dụng"], ["MB-10s", ""]],
    alts: [{ key: "1a", title: "Rẽ nhánh: nhờ PT xem trước (từ MB-09b)", kind: "alt", items: [["MB-09p", ""]] },
      { key: "1b", title: "Lỗi: AI chưa tạo được kế hoạch vừa 45 phút", kind: "err", start: true, items: [["MB-08r", "Tự chuyển sau 2,5 giây"], ["MB-08x", "Chọn 60 phút → về MB-08"]] }] },
  { n: 2, actor: "Hội viên", title: "Đổi bài trong buổi tập", uc: "UC-PLAN-10", goal: "Máy đang bận vẫn tập đúng nhóm cơ, đổi trong 2 chạm và sửa lại được nếu nhầm.",
    alias: { "MB-11": "MB-11v2" },
    main: [["MB-11v2", "Chạm “Đổi bài”"], ["MB-13v2", "Chọn bài → Đổi sang bài này"], ["MB-11sv2", ""]],
    alts: [{ key: "2a", title: "Lỗi: không có bài thay thế phù hợp", kind: "err", start: true, items: [["MB-11x", "Chạm “Đổi bài”"], ["MB-13e", "Bỏ qua hoặc chờ máy → về MB-11v2"]] },
      { key: "2b", title: "Rẽ nhánh: buổi có PT nên không tự đổi", kind: "alt", start: true, items: [["MB-11Lv2", "Nhắn PT → MB-30"]] }] },
  { n: 3, actor: "Hội viên", title: "Gia hạn gói và thanh toán online", uc: "UC-PKG-03 · UC-PAY-01", goal: "Gia hạn trước khi hết hạn, biết chắc tiền đã được ghi nhận.",
    alias: { "MB-21": "MB-21v2" },
    main: [["MB-05", "Chạm “Gia hạn gói”"], ["MB-18", "Chọn gói 3 tháng"], ["MB-19", "Đăng ký gói này"], ["MB-20", "Thanh toán 1.350.000đ"], ["MB-21v2", "Tự chuyển sau 4 giây"], ["MB-22", ""]],
    alts: [{ key: "3a", title: "Rẽ nhánh: rời màn hình khi đang chờ (từ MB-21v2)", kind: "alt", items: [["MB-05p", "Xem → MB-22"]] },
      { key: "3b", title: "Lỗi: thanh toán bị huỷ ở cổng thanh toán", kind: "err", start: true, items: [["MB-20x", "Thanh toán 1.350.000đ"], ["MB-21x", "Tự chuyển sau 2,5 giây"], ["MB-22b", "Thanh toán lại → về MB-20"]] }] },
  { n: 4, actor: "PT", title: "Duyệt kế hoạch do AI gợi ý", uc: "UC-PLAN-07", goal: "Rà nhanh cảnh báo, chỉnh nếu cần và gửi kế hoạch an toàn cho học viên.",
    alias: {},
    main: [["TP-01", "Chọn kế hoạch của Phạm An"], ["TP-02", "Xem cảnh báo, chỉnh bài → Duyệt và gửi"], ["TP-01s", ""]],
    alts: [{ key: "4a", title: "Rẽ nhánh: trả lại để chỉnh (từ TP-02)", kind: "alt", items: [["TP-02r", "Nhập lý do → Trả lại kế hoạch"], ["TP-01r", ""]] }] },
  { n: 5, actor: "Chủ phòng", title: "Động viên hội viên vắng lâu quay lại", uc: "UC-ADM-01 · UC-NOTI-02", goal: "Nhận ra ai đang ngừng đến và gửi một lời mời nhẹ nhàng trước khi họ bỏ hẳn.",
    alias: { "AD-02": "AD-02m" },
    main: [["AD-01", "Hội viên vắng ≥ 14 ngày → Xem tất cả"], ["AD-02m", "Chọn người → Nhắn tin động viên"], ["AD-25", "Chọn mẫu, xem trước → Gửi"], ["AD-25s", "Vài ngày sau → Xem kết quả"], ["AD-25r", ""]],
    alts: [{ key: "5a", title: "Phía hội viên: nhận tin và hẹn buổi quay lại", kind: "alt", start: true, items: [["MB-05n", "Chọn buổi 30 phút"], ["MB-40", "Chọn ngày → Hẹn buổi này"], ["MB-40s", ""]] },
      { key: "5b", title: "Phía hội viên: chọn “Để sau” (từ MB-05n)", kind: "alt", items: [["MB-05l", ""]] },
      { key: "5c", title: "Phòng ngừa lỗi: chọn trúng người vừa được nhắn trong tuần", kind: "err", start: true, items: [["AD-02x", "Nhắn tin động viên"], ["AD-02w", "Nhắn 2 người còn lại → về AD-25"]] }] },
  { n: 6, actor: "Hội viên", title: "Tập một buổi theo kế hoạch đề xuất", uc: "UC-PLAN-08 · UC-PLAN-09", goal: "Biết phải tập gì tiếp theo, ghi kết quả bằng 1 chạm mỗi hiệp và thấy tiến bộ sau buổi.",
    alias: { "MB-11": "MB-11a" }, over: OV6,
    main: [["MB-05", "Bắt đầu buổi tập"], ["MB-11a", "Bắt đầu bài 1"], ["MB-12a", "Tập xong → Xong hiệp 1"], ["MB-12r", "Hết giờ nghỉ → lặp lại tới hiệp cuối"], ["MB-12b", "Xong bài 1"], ["MB-11v2", "Tiếp tục bài 2 (máy bận: Đổi bài, xem Flow 2)"], ["MB-12", "Xong bài 2 → tập tiếp bài 3, 4, 5"], ["MB-11e", "Hoàn thành buổi tập"], ["MB-14", "Chọn cảm nhận → Về Trang chủ"], ["MB-05d", ""]],
    alts: [{ key: "6a", title: "Rẽ nhánh: chưa check-in khi mở buổi tập", kind: "alt", start: true, items: [["MB-11n", "Chạm “Check-in”"], ["MB-23c", "Quét mã ở quầy → về MB-11a"]] },
      { key: "6b", title: "Rẽ nhánh: kết thúc sớm (từ MB-12)", kind: "alt", items: [["MB-12k", "Kết thúc buổi"], ["MB-14e", "Về Trang chủ → MB-05d"]] }] },
];
const flowScreen = (id, fl) => (fl && fl.over && fl.over[id]) || F[id] || NEW[id] || ALLS[id];
const flowIds = (fl) => fl.main.map((x) => x[0]).concat(...fl.alts.map((a) => a.items.map((x) => x[0])));
// đích của liên kết: ưu tiên màn trong cùng flow, nếu không có thì màn gốc ở section UI
const flowResolve = (fl, to) => { const ids = flowIds(fl); const al = fl.alias[to]; const t = al && ids.indexOf(al) >= 0 ? al : to; return ids.indexOf(t) >= 0 ? "F" + fl.n + "/" + t : t; };


// =====================================================================
// BỘ DỰNG FIGMA – UI Hi-fi + Prototype (Bước 8) – Nhóm 11
// Dựng trang "03 UI Hi-fi + Prototype" từ spec, dùng Variables, Text styles,
// Effect styles và component của trang "01 Design System".
// Chạy lại được: chỉ xoá các Section tên bắt đầu "UI · ".
// =====================================================================
const BV = "Be Vietnam Pro", BC = "Barlow Condensed";
const ERR = []; let V = {}; const TS = {}; const ES = {}; const ICONS = {}; const SETS = {};
const FRAMES = {}; const LINKS = []; const NESTED = []; const AUTOS = []; let TSQ = [];
const PM = {
  m: { W: 390, H: 844, pad: 20, gap: 14, btn: 48, icon: 24, cw: 350 },
  lm: { W: 390, H: 0, pad: 20, gap: 16, btn: 48, icon: 24, cw: 350 },
  w: { W: 1440, H: 1024, pad: 32, gap: 20, btn: 44, icon: 20, cw: 1128 },
  lw: { W: 1440, H: 0, pad: 0, gap: 56, btn: 52, icon: 28, cw: 1440 },
  k: { W: 1080, H: 1920, pad: 80, gap: 36, btn: 88, icon: 40, cw: 920 },
};
const STY = {
  m: { h1: "Mobile/H1", h2: "Mobile/H2", h3: "Mobile/H3", t: "Body/M", tb: "Body/M-Strong", tm: "Caption", num: "Metric/M", kpi: "Metric/M" },
  lm: { h1: "Mobile/H1", h2: "Mobile/H2", h3: "Mobile/H3", t: "Body/M", tb: "Body/M-Strong", tm: "Caption", num: "Metric/M", kpi: "Metric/M" },
  w: { h1: "Web/H1", h2: "Web/H2", h3: "Web/H3", t: "Body/M", tb: "Body/M-Strong", tm: "Caption", num: "Metric/M", kpi: "Metric/L" },
  lw: { h1: "Kiosk/Title", h2: "Web/H1", h3: "Web/H3", t: "Body/L", tb: "Body/L-Strong", tm: "Body/M", num: "Metric/M", kpi: "Metric/L" },
  k: { h1: "Kiosk/Title", h2: "Web/H1", h3: "Web/H2", t: "Kiosk/Body", tb: "Kiosk/Button", tm: "Kiosk/Body", num: "Metric/L", kpi: "Metric/L" },
};
const LIGHT = { canvas: "bg/canvas", surface: "bg/surface", box: "bg/surface-muted", text: "text/primary", muted: "text/secondary", faint: "text/tertiary", border: "border/default", strong: "border/strong", brand: "brand/primary", brandSub: "brand/subtle", brandText: "text/brand", onBrand: "text/on-brand", icon: "icon/default", iconBrand: "icon/brand", inverse: "text/inverse", structure: "bg/structure", dim: "text/primary" };
const DARK = Object.assign({}, LIGHT, { canvas: "kiosk/bg", surface: "kiosk/surface", box: "kiosk/surface-raised", text: "kiosk/text-primary", muted: "kiosk/text-secondary", faint: "kiosk/text-secondary", border: "kiosk/border", strong: "kiosk/border", brandSub: "kiosk/surface-raised", brandText: "brand/primary", icon: "kiosk/text-primary", iconBrand: "brand/primary" });
let P = PM.m, S = STY.m, TH = LIGHT;
const FALLBACK = { r: 0.5, g: 0.5, b: 0.5 };
function paint(role, op) {
  const name = TH[role] || role; const v = V[name];
  const p = { type: "SOLID", color: FALLBACK }; if (op != null) p.opacity = op;
  return v ? figma.variables.setBoundVariableForPaint(p, "color", v) : p;
}
const RADN = { 6: "sm", 10: "md", 16: "lg", 24: "xl", 999: "full" };
function bindNum(n, field, varName) { if (V[varName]) { try { n.setBoundVariable(field, V[varName]); } catch (e) { } } }
function frame(name, dir, o) {
  o = o || {};
  const f = figma.createFrame(); f.name = name; f.fills = []; f.clipsContent = false;
  if (dir) { f.layoutMode = dir; f.primaryAxisSizingMode = "AUTO"; f.counterAxisSizingMode = "AUTO"; f.itemSpacing = o.gap || 0; if (o.gap) bindNum(f, "itemSpacing", "space/" + o.gap); }
  if (o.px != null) { f.paddingLeft = o.px; f.paddingRight = o.px; bindNum(f, "paddingLeft", "space/" + o.px); bindNum(f, "paddingRight", "space/" + o.px); }
  if (o.py != null) { f.paddingTop = o.py; f.paddingBottom = o.py; bindNum(f, "paddingTop", "space/" + o.py); bindNum(f, "paddingBottom", "space/" + o.py); }
  if (o.fill) f.fills = [paint(o.fill, o.op)];
  if (o.stroke) { f.strokes = [paint(o.stroke)]; f.strokeWeight = o.sw || 1; f.strokeAlign = "INSIDE"; if (o.dash) f.dashPattern = [6, 4]; }
  if (o.r) { f.cornerRadius = o.r; if (RADN[o.r]) for (const c of ["topLeftRadius", "topRightRadius", "bottomLeftRadius", "bottomRightRadius"]) bindNum(f, c, "radius/" + RADN[o.r]); }
  if (o.align) f.counterAxisAlignItems = o.align;
  if (o.justify) f.primaryAxisAlignItems = o.justify;
  if (o.effect && ES[o.effect]) f.effects = ES[o.effect].effects, EFQ.push([f, o.effect]);
  return f;
}
let EFQ = [];
function fixSize(f, w, h) {
  const ww = w != null ? w : Math.max(f.width, 1), hh = h != null ? h : Math.max(f.height, 1);
  const pm = f.primaryAxisSizingMode, cm = f.counterAxisSizingMode; f.resize(ww, hh);
  if (f.layoutMode === "HORIZONTAL") { f.primaryAxisSizingMode = w != null ? "FIXED" : pm; f.counterAxisSizingMode = h != null ? "FIXED" : cm; }
  else if (f.layoutMode === "VERTICAL") { f.primaryAxisSizingMode = h != null ? "FIXED" : pm; f.counterAxisSizingMode = w != null ? "FIXED" : cm; }
  return f;
}
function txt(s, style, color, o) {
  o = o || {};
  const st = TS[style]; const t = figma.createText();
  if (st) { t.fontName = st.fontName; t.fontSize = st.fontSize; t.lineHeight = st.lineHeight; t.letterSpacing = st.letterSpacing; t.textCase = st.textCase; TSQ.push([t, style]); }
  else t.fontName = { family: BV, style: "Regular" };
  t.characters = String(s);
  t.fills = [paint(color || "text")];
  if (o.align === "center") t.textAlignHorizontal = "CENTER"; if (o.align === "right") t.textAlignHorizontal = "RIGHT";
  t.name = String(s).slice(0, 30);
  return t;
}
function rect(w, h, fill, r) { const x = figma.createRectangle(); x.resize(Math.max(w, 0.01), Math.max(h, 0.01)); x.fills = fill ? [paint(fill)] : []; if (r) x.cornerRadius = r; return x; }
function ellipse(d, fill, stroke, sw) { const e = figma.createEllipse(); e.resize(d, d); e.fills = fill ? [paint(fill)] : []; if (stroke) { e.strokes = [paint(stroke)]; e.strokeWeight = sw || 1.5; } return e; }
function recolor(n, color) { const p = paint(color); for (const v of n.findAll((x) => "strokes" in x && x.strokes && x.strokes.length > 0 && x.type !== "FRAME" && x.type !== "INSTANCE" && x.type !== "COMPONENT")) v.strokes = [p]; }
function icon(name, size, color) {
  const c = ICONS[name] || ICONS.info; const n = c.createInstance(); n.name = "icon/" + name;
  if (size !== 24) n.resize(size, size); recolor(n, color || "icon"); return n;
}
function place(parent, node, o) {
  o = o || {};
  parent.appendChild(node);
  if (parent.layoutMode === "VERTICAL") { if (!o.hug) { if (node.type === "TEXT") node.textAutoResize = "HEIGHT"; node.layoutSizingHorizontal = "FILL"; } }
  else if (parent.layoutMode === "HORIZONTAL") { if (o.grow) { if (node.type === "TEXT") node.textAutoResize = "HEIGHT"; node.layoutSizingHorizontal = "FILL"; } }
  if (o.to) LINKS.push([node, o.to]);
  return node;
}
function centerWrap(node) { const w = frame("center", "HORIZONTAL", { justify: "CENTER" }); w.appendChild(node); return w; }
// ---- DS component helpers ----
function variant(set, props) {
  const s = SETS[set]; if (!s) throw new Error("Thiếu component " + set + " – hãy chạy plugin Bước 6 trước");
  const want = Object.keys(props).map((k) => k + "=" + props[k]);
  const v = s.children.find((c) => { const parts = c.name.split(", "); return want.every((w) => parts.indexOf(w) >= 0); });
  if (!v) throw new Error("Thiếu biến thể " + set + " " + want.join(","));
  return v;
}
function propKey(set, name) { const d = SETS[set].componentPropertyDefinitions; return Object.keys(d).find((k) => k.split("#")[0] === name); }
function inst(set, props, extra) {
  const i = variant(set, props).createInstance();
  if (extra) { const p = {}; for (const k of Object.keys(extra)) { const key = propKey(set, k); if (key) p[key] = extra[k]; } if (Object.keys(p).length) i.setProperties(p); }
  return i;
}
function setText(node, name, value) {
  const t = node.findOne((n) => n.type === "TEXT" && n.name === name); if (!t) return null;
  if (value === "" || value == null) { t.visible = false; return t; }
  t.characters = String(value); return t;
}
function hide(node, name) { const n = node.findOne((x) => x.name === name); if (n) n.visible = false; return n; }
const KIOSK_ICON = { "Quét mã QR": "qr-scan", "Gọi lễ tân": "user", "Thử lại": "face-scan", "Xong": "check", "Quay lại nhận diện khuôn mặt": "face-scan" };
function button(label, kind, o) {
  o = o || {};
  if (P === PM.k) {
    const b = inst("Button/Kiosk", { Style: kind === "p" ? "Primary" : "Secondary" }, { Icon: (ICONS[KIOSK_ICON[label] || "check"] || ICONS.check).id });
    setText(b, "label", label); recolor(b.findOne((n) => n.name === "icon") || b, kind === "p" ? "onBrand" : "kiosk/text-primary");
    return b;
  }
  const b = inst("Button", { Style: ({ p: "Primary", s: "Secondary", g: "Ghost", d: "Danger" })[kind] || "Primary", State: "Default" }, { Label: label });
  return b;
}
function badgeStatus(t) {
  if (/Đang hoạt động/.test(t)) return "Active"; if (/^Còn \d+ ngày/.test(t)) return "Expiring"; if (/hết hạn/i.test(t)) return "Expired";
  if (/Bảo lưu/.test(t)) return "Paused"; if (/Đã dời|Đã đổi/.test(t)) return "Rescheduled"; if (/Sắp hiệu lực/.test(t)) return "Upcoming"; if (/^Chờ/.test(t)) return "Pending";
  if (/^Thành công$/.test(t)) return "Active"; if (/^Từ chối$/.test(t)) return "Expired"; if (/^Không nhận diện$/.test(t)) return "Rescheduled"; if (/^Cần bảo trì$/.test(t)) return "Pending"; if (/^Hỏng$/.test(t)) return "Expired"; if (/^(Bật)$/.test(t)) return "Active"; if (/^(Tắt)$/.test(t)) return "Rescheduled";
  if (/^(Đã duyệt|Đã xác nhận|Đã xử lý|Hợp lệ|Đã hoàn tiền|Đang dạy|Có mặt|Đang chạy|Đã gửi|Hoàn thành)$/.test(t)) return "Active"; if (/^(Lỗi|Đã từ chối|Vắng mặt|Thất bại|Đã huỷ|Không khớp)$/.test(t)) return "Expired"; if (/^(Nháp|Trùng – bỏ qua|Tạm ẩn)$/.test(t)) return "Rescheduled"; if (/^(Mới|Sắp tới|Đã lên lịch)$/.test(t)) return "Upcoming";
  return null;
}
function badge(t) {
  const st = badgeStatus(t);
  if (st) { const b = inst("Status Badge", { Status: st }); setText(b, "label", t); return b; }
  const f = frame("Badge – " + t, "HORIZONTAL", { px: 10, py: 4, fill: "brandSub", r: 999 }); f.appendChild(txt(t, "Label/Badge", "brandText")); return f;
}

// ---------------------------------------------------------------------
function R(b, cw) {
  const type = b[0]; const o = b[b.length - 1] || {};
  const opt = { grow: o.grow, to: o.to };
  switch (type) {
    case "h1": return [txt(b[1], S.h1, "text", { align: o.align }), opt];
    case "h2": return [txt(b[1], S.h2, "text", { align: o.align }), opt];
    case "h3": return [txt(b[1], S.h3, "text", { align: o.align }), opt];
    case "t": return [txt(b[1], S.t, "text", { align: o.align }), opt];
    case "tb": return [txt(b[1], S.tb, "text", { align: o.align }), opt];
    case "tm": { const up = /^[A-ZĐÂĂÊÔƠƯ ·]{4,}$/.test(b[1]); return [txt(b[1], up ? "Overline" : S.tm, up ? "faint" : "muted", { align: o.align }), opt]; }
    case "num": return [txt(b[1], S.num, "text"), Object.assign(opt, { hug: true })];
    case "logo": { const k = P === PM.k || P === PM.lw; const f = frame("Logo " + BRAND, "HORIZONTAL", { gap: 8, align: "CENTER" }); const m = frame("mark", "HORIZONTAL", { justify: "CENTER", align: "CENTER", fill: "brand", r: k ? 10 : 6 }); fixSize(m, k ? 40 : 32, k ? 40 : 32); m.appendChild(icon("dumbbell", k ? 24 : 20, "onBrand")); f.appendChild(m); f.appendChild(txt(BRAND, k ? "Web/H3" : "Body/L-Strong", "text")); return [f, { hug: true }]; }
    case "img": return [imgBox(b[1], b[2], cw), opt];
    case "imgs": { const r = frame("Ảnh trước/sau", "HORIZONTAL", { gap: 8 }); for (const l of b[2]) place(r, imgBox(b[1], l, (cw - 8) / 2, true), { grow: true }); return [r, opt]; }
    case "card": {
      const pad = P === PM.k ? 32 : 16;
      const tint = o.tint === "brand" ? ["brandSub", "brand"] : o.tint === "info" ? ["status/upcoming/bg", null] : null;
      const c = frame("Card", "VERTICAL", { gap: P === PM.k ? 20 : 8, px: pad, py: pad, fill: tint ? tint[0] : "surface", stroke: tint ? tint[1] : (o.selected ? "brand" : "border"), sw: o.selected ? 2 : 1, r: 16, effect: P === PM.k || tint ? null : "Elevation/1 – Card" });
      for (const x of b[1]) { const [n, oo] = R(x, cw - pad * 2); place(c, n, oo); }
      if (o.pad) { const w = frame("Card wrap", "HORIZONTAL", { px: 120 }); place(w, c, { grow: true }); return [w, {}]; }
      return [c, opt];
    }
    case "row": {
      const r = frame("Row", "HORIZONTAL", { gap: o.gap || (P === PM.k ? 24 : P === PM.w || P === PM.lw ? 16 : 10), align: o.align === "MAX" ? "MAX" : "CENTER", justify: o.justify || "MIN" });
      if (o.pad) { r.paddingLeft = 120; r.paddingRight = 120; }
      const inner = o.pad ? cw - 240 : cw; const g = b[1].filter((x) => (x[x.length - 1] || {}).grow).length || 1;
      for (const x of b[1]) { const [n, oo] = R(x, Math.max(60, (inner - (b[1].length - 1) * r.itemSpacing) / g)); place(r, n, oo); }
      return [r, opt];
    }
    case "col": { const c = frame("Col", "VERTICAL", { gap: 2 }); for (const x of b[1]) { const [n, oo] = R(x, cw); place(c, n, oo); } return [c, opt]; }
    case "cols": {
      const ratio = o.ratio || [1, 1]; const sum = ratio.reduce((a, x) => a + x, 0); const g = 24;
      const r = frame("Cols", "HORIZONTAL", { gap: g, align: "MIN" }); if (o.pad) { r.paddingLeft = 120; r.paddingRight = 120; }
      const inner = (o.pad ? cw - 240 : cw) - g * (ratio.length - 1);
      b[1].forEach((col, i) => { const w = Math.floor(inner * ratio[i] / sum); const c = frame("Col " + (i + 1), "VERTICAL", { gap: P === PM.lw ? 24 : 20 }); fixSize(c, w, null); for (const x of col) { const [n, oo] = R(x, w); place(c, n, oo); } r.appendChild(c); });
      return [r, opt];
    }
    case "btn": return [button(b[1], b[2], o), opt];
    case "input": {
      const ph = b[2] || ""; const isValue = ph && !/^(VD|Tối thiểu|Tìm|Không bắt buộc)/.test(ph) && ph !== "••••••••" ? true : false;
      const i = inst("Input", { State: isValue ? "Filled" : "Default" }, { Label: b[1] || " ", Unit: b[3] || " " });
      setText(i, "value", ph || " "); if (!b[1]) hide(i, "label"); if (!b[3]) hide(i, "unit");
      if (!/^Cân nặng/.test(b[1] || "")) hide(i, "helper row");
      if (o.w) { i.resize(o.w, i.height); return [i, Object.assign(opt, { hug: true })]; }
      return [i, opt];
    }
    case "chips": {
      const r = frame("Chips", "HORIZONTAL", { gap: 8 }); r.layoutWrap = "WRAP"; r.counterAxisSpacing = 8;
      b[1].forEach((l, i) => r.appendChild(inst("Chip", { Selected: b[2].indexOf(i) >= 0 ? "true" : "false" }, { Label: l })));
      return [r, opt];
    }
    case "tabs": {
      const r = frame("Tabs", "HORIZONTAL", {}); r.strokes = [paint("border")]; r.strokeTopWeight = 0; r.strokeLeftWeight = 0; r.strokeRightWeight = 0; r.strokeBottomWeight = 1;
      b[1].forEach((l, i) => { const on = i === b[2]; const c = frame("Tab – " + l, "VERTICAL", { py: 12, align: "CENTER" }); if (on) { c.strokes = [paint("brand")]; c.strokeTopWeight = 0; c.strokeLeftWeight = 0; c.strokeRightWeight = 0; c.strokeBottomWeight = 3; c.strokeAlign = "INSIDE"; } c.appendChild(txt(l, on ? "Body/M-Strong" : "Body/M", on ? "text" : "muted", { align: "center" })); place(r, c, { grow: true }); });
      return [r, opt];
    }
    case "list": {
      const c = frame("List", "VERTICAL", { px: 16, fill: "surface", stroke: "border", r: 16 });
      b[1].forEach((it, idx) => {
        const io = it[3] || {};
        const row = frame("Item – " + it[0], "HORIZONTAL", { gap: 12, py: 12, align: "CENTER" });
        if (idx < b[1].length - 1) { row.strokes = [paint("border")]; row.strokeTopWeight = 0; row.strokeLeftWeight = 0; row.strokeRightWeight = 0; row.strokeBottomWeight = 1; }
        if (o.avatar) { const a = frame("avatar", "HORIZONTAL", { justify: "CENTER", align: "CENTER", fill: "brandSub", r: 999 }); fixSize(a, 36, 36); a.appendChild(icon("user", 18, "iconBrand")); row.appendChild(a); }
        const tc = frame("text", "VERTICAL", { gap: 2 }); place(tc, txt(it[0], "Body/M-Strong", "text")); if (it[1]) place(tc, txt(it[1], "Caption", "muted"));
        place(row, tc, { grow: true });
        if (it[2]) row.appendChild(it[2] === "check" ? icon("check", 20, "status/active/fg") : icon(it[2], 20, "icon"));
        place(c, row, { to: io.to });
      });
      return [c, opt];
    }
    case "badge": return [badge(b[1]), Object.assign(opt, { hug: true })];
    case "progress": {
      const c = frame("Progress", "VERTICAL", { gap: 6 });
      const tr = frame("track", "HORIZONTAL", { fill: "box", r: 999 }); fixSize(tr, cw, 8); tr.appendChild(rect(Math.max(1, cw * b[1] / 100), 8, "brand", 999)); place(c, tr);
      if (b[2] || b[3]) { const l = frame("labels", "HORIZONTAL", { justify: "SPACE_BETWEEN" }); l.appendChild(txt(b[2] || " ", "Caption", "muted")); l.appendChild(txt(b[3] || " ", "Caption", "muted")); place(c, l); }
      return [c, opt];
    }
    case "kpis": {
      const r = frame("KPIs", "HORIZONTAL", { gap: 16 });
      b[1].forEach((k, i) => { const hero = i === 0; const c = frame("KPI – " + k[0], "VERTICAL", { gap: 4, px: 20, py: 20, fill: hero ? "structure" : "surface", stroke: hero ? null : "border", r: 16, effect: hero ? null : "Elevation/1 – Card" });
        place(c, txt(k[0], "Body/M", hero ? "kiosk/text-secondary" : "muted")); c.appendChild(txt(k[1], S.kpi, hero ? "inverse" : "text")); if (k[2]) place(c, txt(k[2], "Caption", hero ? "kiosk/text-secondary" : "muted")); place(r, c, { grow: true }); });
      return [r, opt];
    }
    case "chart": {
      const h = b[1]; const f = figma.createFrame(); f.name = "Biểu đồ"; f.resize(cw, h + 28); f.fills = []; f.clipsContent = false;
      for (let i = 0; i < 4; i++) { const ln = figma.createLine(); ln.resize(cw, 0); ln.y = 8 + i * (h - 16) / 3; ln.strokes = [paint("chart/grid")]; ln.strokeWeight = 1; f.appendChild(ln); ln.constraints = { horizontal: "STRETCH", vertical: "MIN" }; }
      const mk = (pts, dash, col) => { const v = figma.createVector(); v.vectorPaths = [{ windingRule: "NONE", data: "M " + pts.map((p) => (p[0] * cw / 300).toFixed(1) + " " + (p[1] * h / 100).toFixed(1)).join(" L ") }]; v.strokes = [paint(col)]; v.strokeWeight = 3; v.strokeCap = "ROUND"; v.strokeJoin = "ROUND"; v.fills = []; if (dash) v.dashPattern = [6, 4]; f.appendChild(v); v.constraints = { horizontal: "SCALE", vertical: "SCALE" }; };
      const body = o.kind ? o.kind === "body" : /cân nặng|tiến độ/i.test(b[2]);
      if (o.kind ? o.kind === "bar" : /cột/i.test(b[2])) { const vals = [22, 38, 30, 54, 48, 70, 96, 88, 64, 40, 30, 18]; const bw = cw / vals.length; vals.forEach((v, i) => { const r = rect(bw * 0.6, (h - 16) * v / 100, i === 6 ? "brand" : "brand/primary-hover", 4); r.opacity = i === 6 ? 1 : 0.45; f.appendChild(r); r.x = i * bw + bw * 0.2; r.y = h - 8 - r.height; r.constraints = { horizontal: "SCALE", vertical: "MAX" }; }); }
      else if (body) { mk([[6, 22], [55, 30], [105, 27], [155, 45], [205, 52], [255, 62], [294, 66]], false, "chart/weight"); mk([[6, 48], [55, 50], [105, 57], [155, 60], [205, 66], [255, 74], [294, 80]], true, "chart/fat"); }
      else mk([[6, 70], [55, 62], [105, 66], [155, 48], [205, 44], [255, 30], [294, 24]], false, "chart/weight");
      const lg = frame("legend", "HORIZONTAL", { gap: 16, align: "CENTER" });
      if (body) for (const it of [["chart/weight", "Cân nặng", false], ["chart/fat", "% mỡ", true]]) { const r = frame(it[1], "HORIZONTAL", { gap: 6, align: "CENTER" }); const s = figma.createLine(); s.resize(18, 0); s.strokes = [paint(it[0])]; s.strokeWeight = 3; if (it[2]) s.dashPattern = [4, 3]; r.appendChild(s); r.appendChild(txt(it[1], "Caption", "muted")); lg.appendChild(r); }
      lg.appendChild(txt(body ? "· " + b[2] : b[2], "Caption", "faint"));
      f.appendChild(lg); lg.x = 0; lg.y = h + 6; lg.constraints = { horizontal: "MIN", vertical: "MAX" };
      return [f, opt];
    }
    case "table": {
      const c = frame("Table", "VERTICAL", { fill: "surface", stroke: "border", r: 10, effect: "Elevation/1 – Card" }); c.clipsContent = true;
      const hdr = frame("Header", "HORIZONTAL", { px: 16, fill: "box", align: "CENTER" });
      const chk = (on) => { const x = frame("chọn", "HORIZONTAL", { justify: "CENTER", align: "CENTER", r: 6, fill: on ? "brand" : "surface", stroke: on ? null : "strong", sw: 1.5 }); fixSize(x, 20, 20); if (on) x.appendChild(icon("check", 14, "onBrand")); const w = frame("ô chọn", "HORIZONTAL", { px: 8, align: "CENTER" }); w.appendChild(x); return w; };
      if (o.check) hdr.appendChild(chk(false));
      for (const h of b[1]) { const cell = frame("th", "HORIZONTAL", { px: 8, py: 12 }); cell.appendChild(txt(h || " ", "Body/M-Strong", "muted")); place(hdr, cell, { grow: true }); }
      place(c, hdr);
      b[2].forEach((rw, ri) => {
        const row = frame("Row " + (ri + 1), "HORIZONTAL", { px: 16, align: "CENTER", fill: o.highlight === ri ? "status/expired/bg" : null }); row.strokes = [paint("border")]; row.strokeTopWeight = 1; row.strokeLeftWeight = 0; row.strokeRightWeight = 0; row.strokeBottomWeight = 0;
        if (o.check) row.appendChild(chk((o.checked || []).indexOf(ri) >= 0));
        rw.forEach((v, ci) => {
          const cell = frame("td", "HORIZONTAL", { px: 8, py: 12, align: "CENTER" }); fixSize(cell, null, 52); cell.counterAxisSizingMode = "FIXED";
          if (v === "✓") cell.appendChild(icon("check", 20, "status/active/fg"));
          else if (v === "○") cell.appendChild(ellipse(16, null, "strong", 2));
          else if (ci > 0 && badgeStatus(v)) cell.appendChild(badge(v));
          else if (/→|^Sửa|^Gia hạn$|^Cập nhật$|^Xuất/.test(v)) cell.appendChild(txt(v, "Body/M-Strong", "brandText"));
          else cell.appendChild(txt(v || " ", ci === 0 ? "Body/M-Strong" : "Body/M", /trước$/.test(v) && /^(\d{2}|9|1[0-9]|2[0-9]|40)/.test(v) && parseInt(v) >= 7 ? "status/pending/fg" : "text"));
          place(row, cell, { grow: true });
        });
        place(c, row, { to: o.to });
      });
      return [c, opt];
    }
    case "icon": {
      if (o.big) {
        const map = P === PM.k ? { check: ["kiosk/success", "kiosk/bg"], "alert-triangle": ["kiosk/warning", "kiosk/bg"], "face-scan": ["kiosk/error", "kiosk/bg"], info: ["kiosk/surface-raised", "kiosk/text-primary"], clock: ["kiosk/warning", "kiosk/bg"] }
          : { check: ["status/active/bg", "status/active/fg"], "alert-triangle": ["status/pending/bg", "status/pending/fg"], "face-scan": ["status/expired/bg", "status/expired/fg"], info: ["status/upcoming/bg", "status/upcoming/fg"], clock: ["status/pending/bg", "status/pending/fg"] };
        const m = map[b[1]] || map.info; const d = P === PM.k ? 168 : 96;
        const c = frame("Icon kết quả", "HORIZONTAL", { justify: "CENTER", align: "CENTER", fill: m[0], r: 999 }); fixSize(c, d, d); c.appendChild(icon(b[1], d / 2, m[1]));
        return [centerWrap(c), {}];
      }
      return [icon(b[1], P.icon, b[1] === "sparkles" ? "iconBrand" : "icon"), Object.assign(opt, { hug: true })];
    }
    case "sp": { const f = frame("spacer", null); f.resize(10, b[1]); return [f, {}]; }
    case "div": return [rect(cw, 1, "border"), {}];
    case "stepper": { const r = frame("Stepper", "HORIZONTAL", { gap: 6, justify: "CENTER" }); for (let i = 0; i < b[1]; i++) { const x = rect(b[1] > 3 ? 10 : (i === b[2] ? 24 : 8), 6, i <= b[2] ? "brand" : "box", 999); if (b[1] > 3) place(r, x, { grow: true }); else r.appendChild(x); } return [r, opt]; }
    case "check": {
      const r = frame("Checkbox", "HORIZONTAL", { gap: 12, align: "MIN" });
      const bx = frame("box", "HORIZONTAL", { justify: "CENTER", align: "CENTER", r: 6, fill: b[2] ? "brand" : "surface", stroke: b[2] ? null : "strong", sw: 1.5 }); fixSize(bx, 22, 22); if (b[2]) bx.appendChild(icon("check", 16, "onBrand"));
      r.appendChild(bx); place(r, txt(b[1], S.t, "text"), { grow: true }); return [r, opt];
    }
    case "radio": {
      const c = frame("Radio group", "VERTICAL", { gap: 8 });
      b[1].forEach((it, i) => { const on = i === b[2]; const row = frame("Option – " + it[0], "HORIZONTAL", { gap: 12, px: 16, py: 12, align: "CENTER", fill: on ? "brandSub" : "surface", stroke: on ? "brand" : "border", sw: on ? 2 : 1, r: 10 });
        const rd = frame("radio", "HORIZONTAL", { justify: "CENTER", align: "CENTER", r: 999, stroke: on ? "brand" : "strong", sw: 2 }); fixSize(rd, 22, 22); if (on) rd.appendChild(ellipse(10, "brand")); row.appendChild(rd);
        const tc = frame("text", "VERTICAL", { gap: 2 }); place(tc, txt(it[0], "Body/M-Strong", "text")); if (it[1]) place(tc, txt(it[1], "Caption", "muted")); place(row, tc, { grow: true }); place(c, row); });
      return [c, opt];
    }
    case "qr": {
      const s = b[1], u = s / 21; const f = figma.createFrame(); f.name = "Mã QR"; f.resize(s + 32, s + 32); f.fills = [paint("surface")]; f.strokes = [paint("border")]; f.strokeWeight = 1; f.cornerRadius = 16;
      for (let y = 0; y < 21; y++) for (let x = 0; x < 21; x++) {
        const fnd = (x < 7 && y < 7) || (x > 13 && y < 7) || (x < 7 && y > 13);
        const on = fnd ? (x % 6 === 0 || y % 6 === 0 || x === 20 || y === 20 || (x > 1 && x < 5 && ((y > 1 && y < 5) || (y > 15 && y < 19))) || (x > 15 && x < 19 && y > 1 && y < 5)) : ((x * 7 + y * 13 + x * y) % 3 === 0);
        if (on) { const r = rect(u, u, "text"); f.appendChild(r); r.x = 16 + x * u; r.y = 16 + y * u; }
      }
      return [centerWrap(f), {}];
    }
    case "cam": {
      const h = b[1]; const f = figma.createFrame(); f.name = "Camera"; f.resize(cw, h); f.fills = [paint(P === PM.k ? "kiosk/surface" : "structure")]; f.cornerRadius = 24;
      let shape;
      if (o.qr) { shape = figma.createRectangle(); shape.resize(cw * 0.42, cw * 0.42); shape.cornerRadius = 16; }
      else { shape = figma.createEllipse(); shape.resize(h * 0.45, h * 0.6); }
      shape.fills = []; shape.strokes = [paint("brand")]; shape.strokeWeight = o.scanning ? 6 : 3; if (!o.scanning) shape.dashPattern = [12, 8]; f.appendChild(shape);
      shape.x = (cw - shape.width) / 2; shape.y = (h - shape.height) / 2 - 12; shape.constraints = { horizontal: "CENTER", vertical: "CENTER" };
      const l = txt(b[2], P === PM.k ? "Body/L" : "Caption", "kiosk/text-secondary", { align: "center" }); f.appendChild(l); l.x = (cw - l.width) / 2; l.y = h - l.height - 16; l.constraints = { horizontal: "CENTER", vertical: "MAX" };
      return [f, opt];
    }
    case "spin": {
      const c = frame("Loading", "VERTICAL", { gap: 16, align: "CENTER" });
      const d = P === PM.k ? 112 : 64; const ring = figma.createFrame(); ring.name = "spinner"; ring.resize(d, d); ring.fills = [];
      ring.appendChild(ellipse(d, null, "box", P === PM.k ? 8 : 5)); const e2 = ellipse(d, null, "brand", P === PM.k ? 8 : 5); e2.arcData = { startingAngle: -Math.PI / 2, endingAngle: 0.6, innerRadius: 1 }; ring.appendChild(e2);
      c.appendChild(ring); place(c, txt(b[1], S.h3, "text", { align: "center" }));
      return [c, opt];
    }
    case "callout": {
      const warn = o.tone === "warn";
      const r = frame("Callout", "HORIZONTAL", { gap: 10, px: 12, py: 12, fill: warn ? "status/pending/bg" : "status/upcoming/bg", align: o.action ? "CENTER" : "MIN", r: 10 });
      r.appendChild(icon(warn ? "clock" : "info", 18, warn ? "status/pending/fg" : "status/upcoming/fg")); place(r, txt(b[1], P === PM.k ? "Body/L" : "Body/M", "text"), { grow: true });
      if (o.action) { const a = txt(o.action, "Body/M-Strong", warn ? "status/pending/fg" : "status/upcoming/fg"); r.appendChild(a); if (o.to) LINKS.push([a, o.to]); }
      return [r, { grow: o.grow }];
    }
    case "lines": { const c = frame("Nội dung", "VERTICAL", { gap: 10 }); for (let i = 0; i < b[1]; i++) c.appendChild(rect(cw * [1, 0.86, 0.92, 0.7, 0.96, 0.6][i % 6], 12, "box", 6)); return [c, {}]; }
    case "ex": {
      const st = b[3]; const vmap = { done: "Completed", swapped: "Swapped" };
      const e = inst("Exercise Card", { State: vmap[st] || "Default" });
      setText(e, "name", b[1]); const metaT = e.findOne((n) => n.type === "TEXT" && n.name === "meta"); if (metaT) metaT.characters = b[2];
      const tags = { current: "Đang tập · Đùi sau, Mông", todo: "Tiếp theo", done: "Đã xong · 4/4 hiệp", swapped: "Đã đổi từ: " + (o.from || "Leg press"), locked: "PT hướng dẫn – không đổi bài trong ứng dụng" };
      setText(e, "tag", tags[st] || "");
      if (st === "current") { e.strokes = [paint("brand")]; e.strokeWeight = 2; }
      if (st === "todo" || st === "locked") hide(e, "swap button");
      if (st === "swapped") { const lb = e.findOne((n) => n.type === "TEXT" && n.name === "label"); if (lb) lb.characters = "Đã đổi"; }
      if (o.swapTo) { const sb = e.findOne((n) => n.name === "swap button"); if (sb) NESTED.push([sb, o.swapTo, e]); }
      return [e, opt];
    }
    case "week": {
      const r = frame("Tuần", "HORIZONTAL", { justify: "SPACE_BETWEEN" }); const d = ["T2", "T3", "T4", "T5", "T6", "T7", "CN"];
      d.forEach((x, i) => { const done = o.done.indexOf(i) >= 0, td = o.today === i, mv = o.moved === i, pl = [0, 2, 5].indexOf(i) >= 0;
        const c = frame(x, "VERTICAL", { gap: 6, align: "CENTER" }); c.appendChild(txt(x, "Caption", "muted"));
        const dot = frame("day", "HORIZONTAL", { justify: "CENTER", align: "CENTER", r: 999, fill: done ? "brand" : td ? "brandSub" : null, stroke: done ? null : td ? "brand" : mv ? "status/neutral/fg" : pl ? "strong" : null, sw: td ? 2 : 1.5, dash: mv }); fixSize(dot, 38, 38);
        dot.appendChild(done ? icon("check", 18, "onBrand") : txt(String(14 + i), "Body/M-Strong", td ? "brandText" : "text")); c.appendChild(dot); r.appendChild(c); });
      return [r, {}];
    }
    case "heat": { const r = frame("Lưới tuần", "HORIZONTAL", { gap: 8 }); r.layoutWrap = "WRAP"; r.counterAxisSpacing = 8; const w = (cw - 40) / 6; for (let i = 0; i < b[1]; i++) r.appendChild(rect(w, 40, [1, 2, 3, 6, 7, 9, 10, 11].indexOf(i) >= 0 ? "brand" : "box", 6)); return [r, {}]; }
    case "otp": { const r = frame("OTP", "HORIZONTAL", { gap: 8 }); for (let i = 0; i < b[1]; i++) { const c = frame("ô " + (i + 1), "HORIZONTAL", { justify: "CENTER", align: "CENTER", fill: "surface", stroke: i === 3 ? "border/focus" : "strong", sw: i === 3 ? 2 : 1, r: 10 }); fixSize(c, 46, 56); if (i < 3) c.appendChild(txt(String([4, 8, 2][i]), "Metric/M", "text")); r.appendChild(c); } return [r, { hug: true }]; }
    case "avatar": { const a = frame("avatar", "HORIZONTAL", { justify: "CENTER", align: "CENTER", fill: "brandSub", r: 999 }); fixSize(a, b[1], b[1]); a.appendChild(icon("user", Math.round(b[1] * 0.45), "iconBrand")); return [a, { hug: true }]; }
    case "state": {
      const s = inst("State Block", { Type: b[1] });
      const ts = s.findAll((n) => n.type === "TEXT");
      if (ts[0]) ts[0].characters = b[2]; if (ts[1]) ts[1].characters = b[3];
      const bi = s.findOne((n) => n.type === "INSTANCE" && n.name.indexOf("Style=") === 0) || s.findAll((n) => n.type === "INSTANCE").pop();
      if (b[4] && ts[2]) ts[2].characters = b[4];
      if (o.to && bi) NESTED.push([bi, o.to, s]);
      return [s, {}];
    }
    case "ex2": {
      const name = b[1], vi = b[2], meta = b[3], st = b[4]; const cur = st === "current", sw = st === "swapped", done = st === "done";
      const c = frame("Exercise v2 – " + name, "VERTICAL", { gap: 12, px: 16, py: 16, fill: "surface", stroke: cur || sw ? "brand" : "border", sw: cur ? 2 : 1, r: 16, effect: "Elevation/1 – Card" });
      const top = frame("row", "HORIZONTAL", { gap: 12, align: "CENTER" });
      const th = frame("thumb", "HORIZONTAL", { justify: "CENTER", align: "CENTER", fill: done ? "status/active/bg" : "box", r: 10 }); fixSize(th, 56, 56); th.appendChild(icon("dumbbell", 26, done ? "status/active/fg" : "icon")); top.appendChild(th);
      const tc = frame("text", "VERTICAL", { gap: 2 }); place(tc, txt(name, "Mobile/H3", done ? "muted" : "text")); place(tc, txt(vi, "Body/M", "muted")); place(tc, txt(meta, "Caption", "faint"));
      if (sw) place(tc, txt("Đã đổi từ: " + (o.from || ""), "Caption", "brandText"));
      if (st === "locked") place(tc, txt("PT hướng dẫn – không đổi bài trong ứng dụng", "Caption", "faint"));
      place(top, tc, { grow: true });
      if (done) { const d = frame("done", "HORIZONTAL", { justify: "CENTER", align: "CENTER", fill: "status/active/fg", r: 999 }); fixSize(d, 32, 32); d.appendChild(icon("check", 18, "icon/inverse")); top.appendChild(d); }
      if (sw) top.appendChild(badge("Đã đổi")); if (st === "locked") top.appendChild(icon("lock", 20, "faint"));
      place(c, top);
      if (cur || sw) {
        const ar = frame("actions", "HORIZONTAL", { gap: 8 });
        const a = frame(cur ? "Nút Đổi bài" : "Nút Khôi phục", "HORIZONTAL", { gap: 6, px: 16, align: "CENTER", r: 999, stroke: "strong", fill: "surface" }); fixSize(a, null, 40);
        a.appendChild(icon(cur ? "swap" : "chevron-left", 18, "icon")); a.appendChild(txt(cur ? "Đổi bài" : "Khôi phục bài gốc", "Body/M-Strong", "text"));
        ar.appendChild(a); place(c, ar); if (cur && o.swapTo) LINKS.push([a, o.swapTo]); if (sw && o.restoreTo) LINKS.push([a, o.restoreTo]);
      }
      return [c, opt];
    }
    case "kpitime": return [txt(b[1], "Metric/L", "text"), opt];
    case "msg": {
      const me = b[2] === "me";
      const row = frame("Tin nhắn", "HORIZONTAL", { justify: me ? "MAX" : "MIN" });
      const col = frame("wrap", "VERTICAL", { gap: 4, align: me ? "MAX" : "MIN" });
      const bub = frame("Bong bóng", "VERTICAL", { px: 14, py: 10, r: 16, fill: me ? "brand" : "surface", stroke: me ? null : "border" });
      fixSize(bub, Math.round(Math.min(cw * 0.78, 30 + String(b[1]).length * 7.4)), null); place(bub, txt(b[1], "Body/M", me ? "onBrand" : "text"));
      col.appendChild(bub); if (b[3]) col.appendChild(txt(b[3], "Caption", "faint")); row.appendChild(col); return [row, opt];
    }
    case "opts": {
      const c = frame("Bài thay thế", "VERTICAL", { gap: 8 });
      b[1].forEach((it, i) => { const on = i === b[2];
        const row = frame("Option – " + it[0], "HORIZONTAL", { gap: 12, px: 12, py: 12, align: "CENTER", fill: on ? "brandSub" : "surface", stroke: on ? "brand" : "border", sw: on ? 2 : 1, r: 12 });
        const th = frame("Ảnh động tác", "HORIZONTAL", { justify: "CENTER", align: "CENTER", fill: "box", r: 10 }); fixSize(th, 64, 64); th.appendChild(icon("dumbbell", 28, "iconBrand")); row.appendChild(th);
        const tc = frame("text", "VERTICAL", { gap: 2 }); place(tc, txt(it[0], "Body/M-Strong", "text")); place(tc, txt(it[1], "Caption", "text")); place(tc, txt(it[2], "Caption", "faint"));
        const lk = frame("Xem cách tập", "HORIZONTAL", { gap: 4, align: "CENTER" }); lk.appendChild(icon("chevron-right", 14, "iconBrand")); lk.appendChild(txt("Xem cách tập", "Body/M-Strong", "brandText")); tc.appendChild(lk);
        place(row, tc, { grow: true });
        const rd = frame("radio", "HORIZONTAL", { justify: "CENTER", align: "CENTER", r: 999, stroke: on ? "brand" : "strong", sw: 2 }); fixSize(rd, 22, 22); if (on) rd.appendChild(ellipse(10, "brand")); row.appendChild(rd);
        place(c, row); });
      return [c, opt];
    }
    default: return [txt("?" + type, "Caption", "muted"), {}];
  }
}
function imgBox(h, label, w, person) {
  const f = figma.createFrame(); f.name = "Ảnh: " + label; f.resize(w || 300, h); f.cornerRadius = 16; f.clipsContent = true;
  f.fills = [{ type: "GRADIENT_LINEAR", gradientTransform: [[0.7, 0.7, 0], [-0.7, 0.7, 0.5]], gradientStops: [{ position: 0, color: { r: 1, g: 0.957, b: 0.929, a: 1 } }, { position: 1, color: { r: 0.945, g: 0.957, b: 0.973, a: 1 } }] }];
  const g = frame("placeholder", "VERTICAL", { gap: 8, align: "CENTER" });
  g.appendChild(icon(person ? "user" : "image", P === PM.k ? 64 : 36, "iconBrand")); g.appendChild(txt(label, P === PM.k ? "Body/L" : "Caption", "muted", { align: "center" }));
  f.appendChild(g); g.x = ((w || 300) - g.width) / 2; g.y = (h - g.height) / 2; g.constraints = { horizontal: "CENTER", vertical: "CENTER" };
  return f;
}
// ---------------------------------------------------------------------
function statusBar(dark) { const r = frame("Status bar", "HORIZONTAL", { px: 24, justify: "SPACE_BETWEEN", align: "CENTER" }); fixSize(r, 390, 44); r.appendChild(txt("9:41", "Body/M-Strong", dark ? "inverse" : "text")); const bat = rect(22, 11, null, 3); bat.strokes = [paint(dark ? "inverse" : "text")]; bat.strokeWeight = 1.5; r.appendChild(bat); return r; }
function iconBtn(name, to) { const s = frame("Nút " + name, "HORIZONTAL", { justify: "CENTER", align: "CENTER", r: 999 }); fixSize(s, 44, 44); if (name) { s.appendChild(icon(name, 22, "icon")); if (to) LINKS.push([s, to]); } return s; }
function appBar(a) {
  if (a.root) {
    const r = frame("Top app bar", "HORIZONTAL", { px: 20, justify: "SPACE_BETWEEN", align: "CENTER" }); r.paddingTop = 4; r.paddingBottom = 8; fixSize(r, 390, null);
    const c = frame("title", "VERTICAL", {}); if (a.sub) c.appendChild(txt(a.sub, "Caption", "faint")); c.appendChild(txt(a.title, a.sub ? "Mobile/H2" : "Mobile/H1", "text")); r.appendChild(c);
    if (a.action) { const b = frame("Nút " + a.action, "HORIZONTAL", { justify: "CENTER", align: "CENTER", r: 999, fill: "surface", stroke: "border" }); fixSize(b, 44, 44); b.appendChild(icon(a.action, 22, "icon")); if (a.action === "bell") { const d = ellipse(9, "brand"); b.appendChild(d); d.layoutPositioning = "ABSOLUTE"; d.x = 26; d.y = 10; } r.appendChild(b); if (a.actionTo) LINKS.push([b, a.actionTo]); }
    return r;
  }
  const r = frame("Top app bar", "HORIZONTAL", { px: 8, gap: 4, align: "CENTER" }); fixSize(r, 390, 56);
  r.appendChild(iconBtn(a.back ? "chevron-left" : null, a.back)); place(r, txt(a.title, "Mobile/H3", "text", { align: "center" }), { grow: true }); r.appendChild(iconBtn(a.action, a.actionTo));
  return r;
}
function bottomNav(items, active) {
  const r = frame("Bottom nav", "HORIZONTAL", { justify: "SPACE_AROUND", align: "MIN", fill: "surface" }); r.paddingTop = 6; fixSize(r, 390, 84);
  r.strokes = [paint("border")]; r.strokeTopWeight = 1; r.strokeLeftWeight = 0; r.strokeRightWeight = 0; r.strokeBottomWeight = 0;
  for (const n of items) {
    let c;
    if (n[0] === "CheckIn") { const on = active === "CheckIn"; c = frame("Check-in", "VERTICAL", { gap: 4, align: "CENTER" }); const fab = frame("fab", "HORIZONTAL", { justify: "CENTER", align: "CENTER", fill: "brand", r: 999, effect: "Elevation/2 – Raised" }); fixSize(fab, 56, 56); fab.appendChild(icon(n[1], 26, "onBrand")); c.appendChild(fab); c.appendChild(txt(n[2], on ? "Label/Nav-Active" : "Label/Nav", on ? "brandText" : "text")); }
    else {
      const on = n[0] === active;
      c = inst("Nav Item", { State: on ? "Active" : "Inactive" }, { Label: n[2], Icon: (ICONS[n[1]] || ICONS.info).id });
      const ic = c.findOne((x) => x.type === "INSTANCE" && x.name.indexOf("Icon/") === 0) || c.findOne((x) => x.type === "INSTANCE");
      if (ic) recolor(ic, on ? "iconBrand" : "icon");
    }
    r.appendChild(c); if (n[3]) LINKS.push([c, n[3]]);
  }
  return r;
}
function overlayToast(root, ov, hasNav, topY) {
  if (ov.action || ov.pos === "top") {
    const t = frame("Toast – " + ov.text.slice(0, 20), "HORIZONTAL", { gap: 12, px: 16, py: 14, align: "CENTER", fill: "status/active/bg", r: 10, effect: "Elevation/3 – Overlay" }); fixSize(t, 358, null);
    t.appendChild(icon("check", 20, "status/active/fg")); place(t, txt(ov.text, "Body/M", "text"), { grow: true });
    if (ov.action) { const a = txt(ov.action, "Body/M-Strong", "status/active/fg"); a.textDecoration = "UNDERLINE"; t.appendChild(a); if (ov.to) LINKS.push([a, ov.to]); }
    root.appendChild(t); t.x = 16; t.y = ov.pos === "top" ? topY + 8 : 844 - (hasNav ? 84 : 0) - 16 - t.height; return;
  }
  const t = inst("Toast", { Type: ov.kind || "Success" }); setText(t, "message", ov.text);
  root.appendChild(t); t.x = 16; t.y = 844 - (hasNav ? 84 : 0) - 16 - t.height; t.resize(358, t.height);
}
async function applyQueues() {
  for (const [n, s] of TSQ) { try { if (!n.removed) await n.setTextStyleIdAsync(TS[s].id); } catch (e) { } }
  for (const [n, s] of EFQ) { try { if (!n.removed) await n.setEffectStyleIdAsync(ES[s].id); } catch (e) { } }
  TSQ = []; EFQ = [];
}
async function buildScreen(s) {
  P = PM[s.p]; S = STY[s.p]; TH = s.p === "k" ? DARK : LIGHT;
  let root;
  const name = s.id + " · " + s.title;
  if (s.p === "m") {
    root = figma.createFrame(); root.name = name; root.resize(390, 844); root.fills = [paint("canvas")]; root.clipsContent = true;
    let y = 0; root.appendChild(statusBar()); y = 44;
    if (s.appbar) { const ab = appBar(s.appbar); root.appendChild(ab); ab.y = y; y += ab.height; }
    const body = frame("Body", "VERTICAL", { gap: 16, px: 20 }); body.paddingTop = s.appbar && s.appbar.root ? 8 : 12; body.paddingBottom = 110; fixSize(body, 390, null);
    root.appendChild(body); body.y = y;
    for (const b of s.body) { const [n, o] = R(b, 350); place(body, n, o); }
    if (s.sticky) { const ft = frame("Nút ghim đáy", "VERTICAL", { px: 20, py: 12, fill: "surface" }); fixSize(ft, 390, null); ft.paddingBottom = 28; ft.strokes = [paint("border")]; ft.strokeTopWeight = 1; ft.strokeBottomWeight = 0; ft.strokeLeftWeight = 0; ft.strokeRightWeight = 0; const [bn, bo] = R(s.sticky, 350); place(ft, bn, bo); root.appendChild(ft); await applyQueues(); ft.y = 844 - ft.height; }
    if (s.nav) { const nv = bottomNav(NAV_M, s.nav); root.appendChild(nv); nv.y = 760; }
    if (s.tnav) { const nv = bottomNav(NAV_T, s.tnav); root.appendChild(nv); nv.y = 760; }
    await applyQueues();
    if (s.overlay) {
      if (s.overlay.type === "toast") overlayToast(root, s.overlay, !!(s.nav || s.tnav), y);
      else {
        const dim = rect(390, 844, "dim"); dim.opacity = 0.5; dim.name = "Lớp phủ"; root.appendChild(dim);
        if (s.overlay.type === "modal") { const m = frame("Modal", "VERTICAL", { gap: 16, px: 24, py: 24, fill: "surface", r: 24, effect: "Elevation/3 – Overlay" }); fixSize(m, 342, null); for (const b of s.overlay.blocks) { const [n, o] = R(b, 294); place(m, n, o); } root.appendChild(m); await applyQueues(); m.x = 24; m.y = Math.round((844 - m.height) / 2); }
        else { const sh = frame("Bottom sheet / Đổi bài", "VERTICAL", { gap: 16, px: 20, fill: "surface", effect: "Elevation/3 – Overlay" }); sh.paddingTop = 12; sh.paddingBottom = 32; sh.topLeftRadius = 24; sh.topRightRadius = 24; fixSize(sh, 390, null);
          const g = frame("grabber", "HORIZONTAL", { justify: "CENTER" }); g.appendChild(rect(40, 4, "strong", 999)); place(sh, g);
          for (const b of s.overlay.blocks) { const [n, o] = R(b, 350); place(sh, n, o); } root.appendChild(sh); await applyQueues(); sh.x = 0; sh.y = 844 - sh.height; }
      }
    }
    if (GRID.m) root.layoutGrids = GRID.m;
  } else if (s.p === "w" && !s.menu) {
    root = figma.createFrame(); root.name = name; root.resize(1440, 1024); root.fills = [paint("canvas")]; root.clipsContent = true;
    const card = frame("Khung đăng nhập", "VERTICAL", { gap: 20, px: 40, py: 40, fill: "surface", stroke: "border", r: 24, effect: "Elevation/1 – Card" }); fixSize(card, 480, null);
    for (const b of s.body) { const [n, o] = R(b, 400); place(card, n, o); }
    root.appendChild(card); await applyQueues(); card.x = 480; card.y = Math.round((1024 - card.height) / 2);
  } else if (s.p === "w") {
    root = figma.createFrame(); root.name = name; root.resize(1440, 1024); root.fills = [paint("canvas")]; root.clipsContent = true;
    const sd = frame("Sidebar", "VERTICAL", { gap: 4, px: 16, py: 24, fill: "surface" }); fixSize(sd, 248, 1024); sd.strokes = [paint("border")]; sd.strokeTopWeight = 0; sd.strokeLeftWeight = 0; sd.strokeBottomWeight = 0; sd.strokeRightWeight = 1;
    root.appendChild(sd); const [lg] = R(["logo", 0, {}], 200); sd.appendChild(lg); const spc = frame("sp", null); spc.resize(10, 24); sd.appendChild(spc);
    place(sd, txt(s.menu === "ad" ? "Quản trị phòng tập" : "Trainer Portal", "Overline", "faint"));
    for (const m of MENUS[s.menu]) { const on = m === s.active; const it = inst("Side Nav Item", { State: on ? "Active" : "Default" }, { Label: m, Icon: (ICONS[MENU_ICONS[m]] || ICONS.info).id }); const ic = it.findOne((x) => x.type === "INSTANCE"); if (ic) recolor(ic, on ? "iconBrand" : "icon"); place(sd, it); if (MENU_LINKS[m] && PLANNED.has(MENU_LINKS[m])) LINKS.push([it, MENU_LINKS[m]]); }
    const main = frame("Main", "VERTICAL", {}); fixSize(main, 1192, 1024); root.appendChild(main); main.x = 248;
    const tb = frame("Top bar", "HORIZONTAL", { gap: 16, px: 32, align: "CENTER", fill: "surface" }); fixSize(tb, null, 72); tb.strokes = [paint("border")]; tb.strokeTopWeight = 0; tb.strokeLeftWeight = 0; tb.strokeRightWeight = 0; tb.strokeBottomWeight = 1;
    if (s.back) tb.appendChild(iconBtn("chevron-left", s.back));
    place(tb, txt(s.pageTitle, "Web/H2", "text"), { grow: true });
    if (s.action) { const ab = button(s.action, "p"); tb.appendChild(ab); if (s.actionTo) LINKS.push([ab, s.actionTo]); }
    tb.appendChild(iconBtn("search")); tb.appendChild(iconBtn("bell"));
    const av = frame("avatar", "HORIZONTAL", { justify: "CENTER", align: "CENTER", fill: "brandSub", r: 999 }); fixSize(av, 40, 40); av.appendChild(txt(s.menu === "ad" ? "PT" : "QM", "Label/Badge", "brandText")); tb.appendChild(av);
    place(main, tb);
    const ct = frame("Content", "VERTICAL", { gap: 24, px: 32, py: 32 }); place(main, ct);
    for (const b of s.body) { const [n, o] = R(b, 1128); place(ct, n, o); }
    if (s.overlay && s.overlay.type === "modal") {
      await applyQueues();
      const dim = rect(1440, 1024, "dim"); dim.opacity = 0.5; dim.name = "Lớp phủ"; root.appendChild(dim);
      const m = frame("Modal", "VERTICAL", { gap: 16, px: 32, py: 32, fill: "surface", r: 24, effect: "Elevation/3 – Overlay" }); fixSize(m, 560, null);
      for (const b of s.overlay.blocks) { const [n, o] = R(b, 496); place(m, n, o); } root.appendChild(m); await applyQueues(); m.x = 440; m.y = Math.round((1024 - m.height) / 2);
    }
    if (s.overlay && s.overlay.type === "toast") {
      await applyQueues();
      const t = frame("Toast – " + s.overlay.text.slice(0, 20), "HORIZONTAL", { gap: 12, px: 20, py: 16, align: "CENTER", fill: "status/active/bg", r: 10, effect: "Elevation/3 – Overlay" }); fixSize(t, 460, null);
      t.appendChild(icon("check", 22, "status/active/fg")); place(t, txt(s.overlay.text, "Body/M-Strong", "text"), { grow: true }); root.appendChild(t); await applyQueues(); t.x = 700; t.y = Math.round((72 - t.height) / 2);
    }
    if (GRID.w) root.layoutGrids = GRID.w;
  } else if (s.p === "k") {
    root = figma.createFrame(); root.name = name; root.resize(1080, 1920); root.fills = [paint("canvas")]; root.clipsContent = true;
    const top = frame("Kiosk header", "HORIZONTAL", { px: 80, justify: "SPACE_BETWEEN", align: "CENTER" }); fixSize(top, 1080, 120); const [lg] = R(["logo", 0, {}], 300); top.appendChild(lg); top.appendChild(txt("18:02", "Metric/M", "text")); root.appendChild(top);
    const body = frame("Body", "VERTICAL", { gap: 40, px: 80 }); body.paddingBottom = 80; fixSize(body, 1080, null); root.appendChild(body); body.y = 120;
    for (const b of s.body) { const [n, o] = R(b, 920); place(body, n, o); }
    if (GRID.k) root.layoutGrids = GRID.k;
  } else {
    const W = s.p === "lw" ? 1440 : 390;
    root = frame(name, "VERTICAL", { gap: s.p === "lw" ? 64 : 20, fill: "surface" }); fixSize(root, W, null); root.clipsContent = true;
    if (s.p === "lw") { root.paddingTop = 28; root.paddingBottom = 64; } else { root.paddingLeft = 20; root.paddingRight = 20; root.paddingTop = 20; root.paddingBottom = 40; }
    for (const b of s.body) { const [n, o] = R(b, s.p === "lw" ? 1440 : 350); place(root, n, o); }
    if (s.p === "lw" && GRID.w) root.layoutGrids = GRID.w; if (s.p === "lm" && GRID.m) root.layoutGrids = GRID.m;
  }
  await applyQueues();
  if (s.auto) AUTOS.push([root, s.auto]);
  return root;
}
// ---------------------------------------------------------------------
let GRID = {}; let PLANNED = new Set();
async function main() {
  for (const st of ["Regular", "Medium", "SemiBold", "Bold"]) await figma.loadFontAsync({ family: BV, style: st });
  for (const st of ["SemiBold", "Bold"]) await figma.loadFontAsync({ family: BC, style: st });
  await figma.loadFontAsync({ family: "Inter", style: "Regular" });
  for (const v of await figma.variables.getLocalVariablesAsync()) V[v.name] = v;
  for (const t of await figma.getLocalTextStylesAsync()) TS[t.name] = t;
  for (const e of await figma.getLocalEffectStylesAsync()) ES[e.name] = e;
  const ds = figma.root.children.find((p) => p.name === "01 Design System");
  if (!ds) { figma.closePlugin("Không thấy trang 01 Design System – hãy chạy plugin Bước 6 trước."); return; }
  await ds.loadAsync();
  for (const c of ds.findAllWithCriteria({ types: ["COMPONENT"] })) if (c.name.indexOf("Icon/") === 0) ICONS[c.name.slice(5)] = c;
  for (const c of ds.findAllWithCriteria({ types: ["COMPONENT_SET"] })) SETS[c.name] = c;
  const need = ["Button", "Button/Kiosk", "Status Badge", "Chip", "Input", "Toast", "Exercise Card", "State Block", "Nav Item", "Side Nav Item"];
  const miss = need.filter((n) => !SETS[n]).concat(ICONS.info ? [] : ["Icon/*"]);
  if (miss.length) { figma.closePlugin("Thiếu component Design System: " + miss.join(", ") + ". Hãy chạy plugin Bước 6 rồi chạy lại."); return; }
  const gs = await figma.getLocalGridStylesAsync();
  const g = (n) => { const s = gs.find((x) => x.name.indexOf(n) >= 0); return s ? s.layoutGrids.map((l) => Object.assign({}, l, { visible: false })) : null; };
  GRID = { m: g("Mobile"), w: g("Web"), k: g("Kiosk") };
  const page = figma.root.children.find((p) => p.name === "03 UI Hi-fi + Prototype");
  if (!page) { figma.closePlugin("Không thấy trang 03 UI Hi-fi + Prototype – hãy chạy plugin Gym Hi-fi Builder trước."); return; }
  await figma.setCurrentPageAsync(page);
  // chỉ xoá các section do chính plugin này tạo
  for (const n of page.children.slice()) if (n.type === "SECTION" && n.name.indexOf("FLOW · ") === 0) n.remove();
  // màn gốc để nối các lối ra khỏi flow
  for (const sec of page.children) if (sec.type === "SECTION" && sec.name.indexOf("UI · ") === 0)
    for (const f of sec.children) if (f.type === "FRAME") { const i = f.name.indexOf(" · "); const id = i > 0 ? f.name.slice(0, i) : ""; if (ALLS[id] && !FRAMES[id]) FRAMES[id] = f; }
  const nOrig = Object.keys(FRAMES).length;
  PLANNED = new Set(Object.keys(ALLS));
  let X = 0, Y = 0; { let top = Infinity; for (const n of page.children) { X = Math.max(X, n.x + n.width); top = Math.min(top, n.y); } if (X) X += 400; Y = top === Infinity ? 0 : top; }
  const sections = []; let made = 0;
  const label = async (sec, s, style, color, x, y, w, align) => { TH = LIGHT; const t = txt(s, style, color, align ? { align } : undefined); sec.appendChild(t); if (w) { t.textAutoResize = "HEIGHT"; t.resize(w, t.height); } t.x = x; t.y = y; await applyQueues(); return t; };
  for (const fl of MAIN_FLOWS) {
    try {
      
      const sec = figma.createSection(); sec.name = "FLOW · " + fl.n + " " + fl.actor + " – " + fl.title; sec.x = X; sec.y = Y;
      await label(sec, "Flow " + fl.n + " · " + fl.title, "Kiosk/Title", "text", 80, 72);
      await label(sec, fl.actor + "  ·  " + fl.uc + "  ·  Mục tiêu: " + fl.goal, "Body/L", "muted", 80, 140);
      let y = 210, maxW = 0;
      const rows = [{ key: "" + fl.n, title: "Đường chính", kind: "main", items: fl.main }].concat(fl.alts);
      for (const r of rows) {
        const web = flowScreen(r.items[0][0], fl).p === "w"; const FW = web ? 1440 : 390, FH = web ? 1024 : 844, GAP = web ? 280 : 200;
        await label(sec, (r.kind === "main" ? "" : r.key + " · ") + r.title, "Web/H2", r.kind === "err" ? "status/expired/fg" : r.kind === "alt" ? "status/upcoming/fg" : "brandText", 80, y); y += 52;
        let x = 80;
        for (let i = 0; i < r.items.length; i++) {
          const [id, act] = r.items[i]; const s = flowScreen(id, fl);
          const cap = await label(sec, (i + 1) + ". " + s.title.replace(/ \((v2|mới)\)$/, "") + "  ·  " + id, web ? "Web/H2" : "Body/M-Strong", s.isNew ? "brandText" : "muted", x, y, FW);
          const a = LINKS.length, b = NESTED.length, c = AUTOS.length;
          let f; try { f = await buildScreen(s); } catch (e) { ERR.push(id + ": " + e.message); x += FW + GAP; continue; }
          for (let k = a; k < LINKS.length; k++) LINKS[k][1] = flowResolve(fl, LINKS[k][1]);
          for (let k = b; k < NESTED.length; k++) NESTED[k][1] = flowResolve(fl, NESTED[k][1]);
          for (let k = c; k < AUTOS.length; k++) AUTOS[k][1] = { to: flowResolve(fl, AUTOS[k][1].to), t: AUTOS[k][1].t };
          sec.appendChild(f); f.x = x; f.y = y + 48; FRAMES["F" + fl.n + "/" + id] = f; made++;
          if (act) {
            TH = LIGHT; const last = i === r.items.length - 1; const mid = y + 48 + Math.round(FH / 2); const ax = x + FW + 20;
            const col = r.kind === "err" ? "status/expired/fg" : "brand";
            if (!last) { const ln = rect(GAP - 56, 4, col, 2); ln.name = "Mũi tên"; sec.appendChild(ln); ln.x = ax; ln.y = mid - 2;
              const hd = icon("chevron-right", 32, last ? "muted" : (r.kind === "err" ? "status/expired/fg" : "iconBrand")); sec.appendChild(hd); hd.x = ax + GAP - 56 - 18; hd.y = mid - 16; }
            await label(sec, act, web ? "Web/H3" : "Body/M-Strong", "text", ax, mid + 20, GAP - 40, last ? undefined : "center");
          }
          x += FW + GAP;
        }
        maxW = Math.max(maxW, x - GAP + (r.items[r.items.length - 1][1] ? GAP : 0)); y += 48 + FH + 100;
      }
      sec.resizeWithoutConstraints(maxW + 80, y - 20); Y += y - 20 + 240; sections.push(sec);
    } catch (e) { ERR.push("Flow " + fl.n + ": " + e.message); }
  }
  // prototype
  let linked = 0; const act = (id, d) => [{ type: "NODE", destinationId: id, navigation: "NAVIGATE", transition: d ? { type: "DISSOLVE", easing: { type: "EASE_OUT" }, duration: d } : null }];
  const click = (id, d) => [{ trigger: { type: "ON_CLICK" }, actions: act(id, d) }];
  for (const [node, to] of LINKS) { const target = FRAMES[to]; if (!target || !node || node.removed) continue;
    try { await node.setReactionsAsync(click(target.id, 0.2)); linked++; } catch (e) { try { await node.setReactionsAsync(click(target.id)); linked++; } catch (e2) { if (ERR.length < 10) ERR.push("Liên kết " + to + ": " + e2.message); } } }
  for (const [node, to, parent] of NESTED) { const target = FRAMES[to]; if (!target) continue;
    try { await node.setReactionsAsync(click(target.id)); linked++; } catch (e) { try { await parent.setReactionsAsync(click(target.id)); linked++; } catch (e2) { if (ERR.length < 10) ERR.push("Liên kết " + to + ": " + e2.message); } } }
  for (const [fr, a] of AUTOS) { const target = FRAMES[a.to]; if (!target) continue;
    try { await fr.setReactionsAsync([{ trigger: { type: "AFTER_TIMEOUT", timeout: a.t }, actions: act(target.id, 0.3) }]); linked++; } catch (e) { if (ERR.length < 10) ERR.push("Tự chuyển " + a.to + ": " + e.message); } }
  // điểm bắt đầu: giữ các flow cũ, thêm flow chính
  let nStart = 0;
  try {
    const mine = []; for (const fl of MAIN_FLOWS) { mine.push(["Flow " + fl.n + " · " + fl.actor + ": " + fl.title, "F" + fl.n + "/" + fl.main[0][0]]); for (const a of fl.alts) if (a.start) mine.push(["Flow " + a.key + " · " + a.title, "F" + fl.n + "/" + a.items[0][0]]); }
    const live = new Set(); for (const f of Object.values(FRAMES)) live.add(f.id);
    const old = (page.flowStartingPoints || []).filter((s) => live.has(s.nodeId) && s.name.indexOf("Flow ") !== 0).map((s) => ({ nodeId: s.nodeId, name: s.name }));
    const add = mine.filter((m) => FRAMES[m[1]]).map((m) => ({ nodeId: FRAMES[m[1]].id, name: m[0] })); nStart = add.length;
    page.flowStartingPoints = add.concat(old);
  } catch (e) { ERR.push("Điểm bắt đầu: " + e.message); }
  if (sections.length) figma.viewport.scrollAndZoomIntoView(sections);
  const tail = nOrig ? "" : " Không thấy màn gốc (section UI ·) nên các lối ra khỏi flow chưa được nối.";
  figma.closePlugin((ERR.length ? "Xong một phần. Lỗi: " + ERR.slice(0, 6).join(" | ") + ". " : "") + "Đã dựng " + sections.length + " flow, " + made + " màn hình, " + linked + " liên kết, " + nStart + " điểm bắt đầu." + tail);
}
main().catch((e) => figma.closePlugin("Lỗi: " + (e && e.message ? e.message : String(e))));
