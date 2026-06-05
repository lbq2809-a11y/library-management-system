package com.haui.resource;

import com.haui.entity.Sach;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

@Path("/api/sach")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SachResource {

    @GET
    public List<Sach> getAll(@QueryParam("search") String search) {
        if (search != null && !search.trim().isEmpty()) {
            return Sach.list("tenSach like ?1 or theLoai like ?1", "%" + search + "%");
        }
        return Sach.listAll();
    }

    @POST
    @Path("/admin")
    @Transactional
    public Response create(Sach sach) {
        sach.persist();
        return Response.status(Response.Status.CREATED).entity(sach).build();
    }

    @PUT
    @Path("/admin/{id}")
    @Transactional
    public Sach update(@PathParam("id") Long id, Sach updated) {
        Sach entity = Sach.findById(id);
        if (entity == null) {
            throw new WebApplicationException("Không tìm thấy sách!", 404);
        }
        
        entity.tenSach = updated.tenSach;
        entity.tacGia = updated.tacGia;
        entity.theLoai = updated.theLoai;
        entity.soLuong = updated.soLuong;
        // Gán trực tiếp qua thuộc tính ánh xạ cấu trúc dữ liệu
        entity.hinhAnh = updated.hinhAnh; 
        
        return entity;
    }

    @DELETE
    @Path("/admin/{id}")
    @Transactional
    public Response delete(@PathParam("id") Long id) {
        Sach entity = Sach.findById(id);
        if (entity == null) {
            throw new WebApplicationException("Không tìm thấy sách!", 404);
        }
        entity.delete();
        return Response.status(Response.Status.NO_CONTENT).build();
    }
}