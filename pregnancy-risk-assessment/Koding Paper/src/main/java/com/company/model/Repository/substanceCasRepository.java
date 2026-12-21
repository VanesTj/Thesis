package com.company.model.Repository;

import com.company.model.Entity.IdentitasEntity;
import com.company.model.Entity.hazardEntity;
import com.company.model.Entity.substanceCasEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface substanceCasRepository extends JpaRepository<substanceCasEntity, String> {
//    substanceCasEntity findBySubstanceName(String substanceName);
@Query(
        value =
                "SELECT * FROM SUBSTANCE_CAS " +
                        "WHERE LOWER(TRIM(SUBSTANCE_NAME)) = LOWER(TRIM(:name))",
        nativeQuery = true
)
substanceCasEntity findCleanName(
        @Param("name") String name
);
    @Query(
            value = "SELECT * FROM SUBSTANCE_CAS WHERE TRIM(CAS_ID) = TRIM(:casId)",
            nativeQuery = true
    )
    substanceCasEntity findByCasIdTrimmed(@Param("casId") String casId);


}
