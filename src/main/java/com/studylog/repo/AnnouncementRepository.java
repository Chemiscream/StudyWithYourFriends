package com.studylog.repo;

import com.studylog.model.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    /** 全部公告，最新在前（按 id 倒序，同一秒内发布的也严格有序）。 */
    List<Announcement> findTop200ByOrderByIdDesc();
}
