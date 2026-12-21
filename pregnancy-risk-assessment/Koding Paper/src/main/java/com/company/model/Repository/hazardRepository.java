
package com.company.model.Repository;

import com.company.model.Entity.hazardEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface hazardRepository extends JpaRepository<hazardEntity, String> {

    @Query(
            value = "SELECT * FROM HAZARD WHERE TRIM(CAS_ID) = TRIM(:casId)",
            nativeQuery = true
    )
    List<hazardEntity> findByCasIdQuery(
            @Param("casId") String casId
    );


    @Query(
            value = "SELECT * FROM HAZARD WHERE LOWER(TRIM(SUBSTANCE_NAME)) = LOWER(TRIM(:substanceName))",
            nativeQuery = true
    )
    List<hazardEntity> findByExactSubstanceName(
            @Param("substanceName") String substanceName
    );
}
