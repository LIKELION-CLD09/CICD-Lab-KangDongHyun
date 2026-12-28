package com.proj.part2;

import com.proj.part2.domain.SharedResource;
import com.proj.part2.dto.ResourceDto.*;
import com.proj.part2.repository.ResourceRepository;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo")
@Order(2)
class DemoResourceSeed implements ApplicationRunner {
    private final DemoSeedHistory history;
    private final ResourceRepository resources;

    DemoResourceSeed(DemoSeedHistory history, ResourceRepository resources) {
        this.history = history;
        this.resources = resources;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!history.claim("resources-v1")) return;

        room("새싹 회의실", "2층 201호", "소규모 면담용 회의실", 4, "화이트보드");
        room("나무 회의실", "2층 202호", "팀 회의용 공간", 6, "모니터", "화이트보드");
        room("숲 회의실", "3층 301호", "원격 협업용 회의실", 8, "화상회의 장비");
        room("바다 회의실", "3층 302호", "워크숍용 회의실", 12, "빔프로젝터", "화이트보드");
        room("하늘 회의실", "4층 401호", "발표 및 세미나용 회의실", 20, "스크린", "마이크");

        equipment("업무용 노트북", "출장용 경량 노트북", "노트북", "ThinkPad X1 Carbon", "DEMO-EQ-001");
        equipment("휴대용 프로젝터", "이동식 발표용 프로젝터", "프로젝터", "LG CineBeam Q", "DEMO-EQ-002");
        equipment("화상회의 웹캠", "원격 회의용 USB 카메라", "웹캠", "Logitech C920", "DEMO-EQ-003");
        equipment("회의용 스피커폰", "그룹 통화용 스피커폰", "음향 장비", "Jabra Speak 510", "DEMO-EQ-004");
        equipment("발표용 리모컨", "슬라이드 전환용 무선 리모컨", "프레젠터", "Logitech R400", "DEMO-EQ-005");
    }

    private void room(String name, String location, String description, int capacity, String... amenities) {
        resources.save(new SharedResource(new Create(name, Type.MEETING_ROOM, description, location,
                Status.AVAILABLE, new Room(capacity, List.of(amenities)), null)));
    }

    private void equipment(String name, String description, String category, String model, String number) {
        resources.save(new SharedResource(new Create(name, Type.EQUIPMENT, description, "2층 장비 보관실",
                Status.AVAILABLE, null, new Equipment(category, model, number))));
    }
}
