package com.haui.resource;

import com.haui.entity.MuonTra;
import com.haui.entity.Sach;
import com.haui.entity.User;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Path("/api/muontra")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class MuonTraResource {

    @GET
    public List<MuonTra> getAll() {
        return MuonTra.listAll();
    }

    // 1. SINH VIÊN ĐĂNG KÝ MƯỢN
    @POST
    @Transactional
    public Response dangKyMuon(Map<String, Object> body) {
        String username = (String) body.get("username");
        String ngayHenTraStr = (String) body.get("ngayHenTra");
        
        Long sachId = null;
        if (body.get("sachId") != null) {
            sachId = Long.valueOf(body.get("sachId").toString());
        }

        if (username == null || sachId == null || ngayHenTraStr == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("message", "Thiếu thông tin đăng ký mượn!")).build();
        }

        User user = User.find("username", username).firstResult();
        if (user == null) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("message", "User không tồn tại")).build();
        }

        Sach sach = Sach.findById(sachId);
        if (sach == null || sach.soLuong <= 0) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("message", "Sách không tồn tại hoặc đã hết trong kho")).build();
        }

        MuonTra phieu = new MuonTra();
        phieu.username = username;
        phieu.sachId = sachId;
        phieu.tenSach = sach.tenSach;
        phieu.ngayMuon = LocalDate.now(); 
        phieu.ngayHenTra = LocalDate.parse(ngayHenTraStr); 
        phieu.trangThai = "CHO_DUYET"; 
        
        phieu.persist();

        return Response.status(Response.Status.CREATED).entity(phieu).build();
    }

    // 2. ADMIN PHÊ DUYỆT CHO MƯỢN (CHÍNH THỨC TRỪ KHO SÁCH)
    @PUT
    @Path("/duyet/{id}")
    @Transactional
    public Response duyetChoMuon(@PathParam("id") Long id) {
        MuonTra phieu = MuonTra.findById(id);
        if (phieu == null || !"CHO_DUYET".equals(phieu.trangThai)) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("message", "Phiếu không hợp lệ")).build();
        }

        Sach sach = Sach.findById(phieu.sachId);
        if (sach == null || sach.soLuong <= 0) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("message", "Sách trong kho đã hết, không thể duyệt")).build();
        }

        sach.soLuong = sach.soLuong - 1;
        phieu.ngayMuon = LocalDate.now(); 
        phieu.trangThai = "DANG_MUON";

        return Response.ok(phieu).build();
    }

    // 3. ADMIN TỪ CHỐI YÊU CẦU MƯỢN (KHÔNG TRỪ KHO SÁCH)
    @PUT
    @Path("/tuchoi/{id}")
    @Transactional
    public Response tuChoiMuon(@PathParam("id") Long id) {
        MuonTra phieu = MuonTra.findById(id);
        if (phieu == null || !"CHO_DUYET".equals(phieu.trangThai)) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("message", "Phiếu không ở trạng thái chờ duyệt")).build();
        }

        phieu.trangThai = "TU_CHOI"; // Chuyển trạng thái từ chối yêu cầu
        return Response.ok(phieu).build();
    }

    // 4. ADMIN XÁC NHẬN TRẢ SÁCH (CỘNG LẠI VÀO KHO SÁCH)
    @PUT
    @Path("/tra/{id}")
    @Transactional
    public Response traSach(@PathParam("id") Long id) {
        MuonTra phieu = MuonTra.findById(id);
        if (phieu == null || !"DANG_MUON".equals(phieu.trangThai)) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("message", "Phiếu không ở trạng thái đang mượn")).build();
        }

        Sach sach = Sach.findById(phieu.sachId);
        if (sach != null) {
            sach.soLuong = sach.soLuong + 1;
        }

        phieu.trangThai = "DA_TRA";
        return Response.ok(phieu).build();
    }
}