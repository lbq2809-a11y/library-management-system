package com.haui.resource;

import com.haui.entity.User;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;

@Path("/api/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UserResource {

    // Tạo một cấu trúc Object cố định để ép Jackson trả về JSON chuẩn 100%
    public static record AuthResponse(Long id, String username, String role) {}

    // 1. API ĐĂNG KÝ TÀI KHOẢN
    @POST
    @Path("/register")
    @Transactional
    public Response register(User newUser) {
        User existingUser = User.find("username", newUser.username).firstResult();
        if (existingUser != null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("message", "Tài khoản này đã tồn tại rồi!"))
                    .build();
        }

        newUser.role = "USER";
        newUser.persist();

        return Response.ok(Map.of("message", "Đăng ký tài khoản thành công!")).build();
    }

    // 2. API ĐĂNG NHẬP THỰC TẾ (ÉP KIỂU QUA RECORD VÀ ĐỂ TRIM LOẠI BỎ KHOẢNG TRẮNG)
    @POST
    @Path("/login")
    public Response login(User credentials) {
        // Tìm tài khoản trong Database
        User user = User.find("username = ?1 AND password = ?2", credentials.username, credentials.password).firstResult();
        
        if (user == null) {
            return Response.status(Response.Status.UNAUTHORIZED)
                    .entity(Map.of("message", "Sai tài khoản hoặc mật khẩu!"))
                    .build();
        }

        // Dùng .trim() để xóa sạch khoảng trắng thừa nếu có trong DB, sau đó viết HOA toàn bộ
        String roleSạch = (user.role != null) ? user.role.trim().toUpperCase() : "USER";

        // Trả về Object cụ thể, Jackson bắt buộc phải sinh ra JSON dạng: {"id":..., "username":..., "role":...}
        AuthResponse responseData = new AuthResponse(user.id, user.username, roleSạch);

        return Response.ok(responseData).build();
    }

    // ================================================================
    // CHỨC NĂNG MỞ RỘNG: QUẢN LÝ ĐỘC GIẢ (ĐỒNG BỘ VỚI TAB TRÊN WEB)
    // ================================================================

    // 3. API LẤY TOÀN BỘ DANH SÁCH NGƯỜI DÙNG (DÀNH CHO TAB ADMIN)
    @GET
    @Path("/users")
    public List<User> getAllUsers() {
        return User.listAll();
    }

// 4. API XÓA TÀI KHOẢN ĐỘC GIẢ (ĐÃ CHẶN KHI ĐANG MƯỢN SÁCH)
    @DELETE
    @Path("/users/{id}")
    @Transactional
    public Response deleteUser(@PathParam("id") Long id) {
        User u = User.findById(id);
        if (u == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("message", "Không tìm thấy người dùng!"))
                    .build();
        }

        // Bổ sung kiểm tra: Tìm xem user này có phiếu nào đang ở trạng thái "DANG_MUON" không
        // Lưu ý: com.haui.entity.MuonTra cần phải được import ở đầu file nếu chưa có
        long soSachDangMuon = com.haui.entity.MuonTra.count("username = ?1 AND trangThai = 'DANG_MUON'", u.username);
        
        if (soSachDangMuon > 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("message", "Không thể xóa! Độc giả này đang mượn " + soSachDangMuon + " cuốn sách chưa trả."))
                    .build();
        }

        u.delete();
        return Response.noContent().build();
    }
    @GET
    @Path("/thong-ke")
    public Response getThongKe() {
        try {
            // 1. Đếm tổng số sách trong kho
            long tongSoSach = com.haui.entity.Sach.count();

            // 2. Đếm số lượng phiếu dựa theo đúng biến 'trangThai' viết liền trong Entity
            long dangMuon = com.haui.entity.MuonTra.count("trangThai = 'DANG_MUON'");

            // 3. Tính tổng số tiền phạt phát sinh an toàn
            Double tongTienPhatObj = com.haui.entity.MuonTra.getEntityManager()
                    .createQuery("SELECT SUM(m.tienPhat) FROM MuonTra m", Double.class)
                    .getSingleResult();
            double tongTienPhat = (tongTienPhatObj != null) ? tongTienPhatObj : 0.0;

            // Trả về JSON sạch cho Frontend nhận diện
            return Response.ok(Map.of(
                "tongSach", tongSoSach,
                "dangMuon", dangMuon,
                "tienPhat", tongTienPhat
            )).build();
            
        } catch (Exception e) {
            e.printStackTrace();
            // Nếu có lỗi phát sinh ngoài ý muốn, trả về object an toàn tránh sập giao diện
            return Response.ok(Map.of("tongSach", 0, "dangMuon", 0, "tienPhat", 0)).build();
        }
    }
}