package vn.tqd.mobilemall.mallservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import vn.tqd.mobilemall.mallservice.entity.Production;

@Repository
public interface ProductRepository extends JpaRepository<Production, Integer> {

    // Tìm kiếm theo tên (VD: tìm "iphone" ra List các iphone)
    List<Production> findByNameContainingIgnoreCase(String name);

    // Lấy danh sách sản phẩm còn hàng (stock > 0)
    List<Production> findByStockGreaterThan(int minStock);

    // --- CÁI NÀY VẪN GIỮ NGUYÊN ---
    // Vì nó quan trọng để trừ kho an toàn
    @Modifying
    @Transactional
    @Query("UPDATE Production p SET p.stock = p.stock - :quantity WHERE p.id = :id AND p.stock >= :quantity")
    int decreaseStock(Integer id, int quantity);
}
