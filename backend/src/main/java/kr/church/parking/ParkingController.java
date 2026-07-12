package kr.church.parking;

import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@RequestMapping("/api/parking-lots")
public class ParkingController {
    private final Map<String, ParkingLot> lots = new LinkedHashMap<>();

    public ParkingController() {
        save(new ParkingLot("1", "제1주차장", "북쪽", 80, 24));
        save(new ParkingLot("2", "제2주차장", "동쪽", 55, 37));
        save(new ParkingLot("3", "제3주차장", "남쪽", 70, 61));
        save(new ParkingLot("4", "제4주차장", "서쪽", 45, 8));
    }

    @GetMapping
    public synchronized List<ParkingLot> findAll() { return new ArrayList<>(lots.values()); }

    @PatchMapping("/{id}")
    public synchronized ResponseEntity<?> update(@PathVariable String id, @RequestBody OccupancyRequest request, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(401).body(Map.of("message", "관리자 로그인이 필요합니다."));
        ParkingLot current = lots.get(id);
        if (current == null) return ResponseEntity.notFound().build();
        if (request.occupied() < 0 || request.occupied() > current.capacity()) return ResponseEntity.badRequest().build();
        ParkingLot updated = new ParkingLot(current.id(), current.name(), current.direction(), current.capacity(), request.occupied());
        save(updated);
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/simulate")
    public synchronized ResponseEntity<?> simulate(HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(401).body(Map.of("message", "관리자 로그인이 필요합니다."));
        lots.replaceAll((id, lot) -> new ParkingLot(lot.id(), lot.name(), lot.direction(), lot.capacity(),
                ThreadLocalRandom.current().nextInt(lot.capacity() + 1)));
        return ResponseEntity.ok(findAll());
    }

    private void save(ParkingLot lot) { lots.put(lot.id(), lot); }
    private boolean isAdmin(HttpSession session) { return Boolean.TRUE.equals(session.getAttribute(AuthController.ADMIN_SESSION)); }
    public record OccupancyRequest(int occupied) {}
}
