package kr.church.parking;

public record ParkingLot(String id, String name, String direction, int capacity, int occupied) {
    public ParkingLot {
        if (capacity < 1) throw new IllegalArgumentException("수용 가능 대수는 1 이상이어야 합니다.");
        if (occupied < 0 || occupied > capacity) throw new IllegalArgumentException("사용 대수가 올바르지 않습니다.");
    }

    public int getAvailable() { return capacity - occupied; }
    public int getOccupancyRate() { return Math.round((occupied * 100f) / capacity); }
}
