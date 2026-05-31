package com.company.model.Repository;

import com.company.model.Entity.IdentitasEntity;
import org.hibernate.sql.Select;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.web.servlet.tags.form.SelectTag;

import java.lang.annotation.Native;
import java.util.List;

@Repository
public interface IdentitasRepository extends JpaRepository<IdentitasEntity, String> {
    IdentitasEntity findByNama(String nama);

}
