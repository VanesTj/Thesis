package com.company.model.Repository;

import com.company.model.Entity.IdentitasEntity;
import com.company.model.Entity.casCidEntity;
import com.company.model.Entity.substanceCasEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface casCidRepository extends JpaRepository<casCidEntity, String> {
//    casCidEntity findByCasId(String casId);

    @Query(
            value =
                    "SELECT * FROM CAS_CID " +
                            "WHERE TRIM(CAS_ID)=TRIM(:casId)",
            nativeQuery = true
    )
    casCidEntity getbyCasId(
            @Param("casId") String casId
    );
}
