package com.gomets.player.persistence;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlayerJpaRepository extends JpaRepository<PlayerEntity, Long> {

	@Query("""
			SELECT p FROM PlayerEntity p
			WHERE p.nameEn LIKE CONCAT(:query, '%')
			   OR p.nameEn LIKE CONCAT('% ', :query, '%')
			ORDER BY p.active DESC, p.nameEn ASC
			""")
	List<PlayerEntity> searchByNameEnWordPrefix(@Param("query") String query, Pageable pageable);

	@Query("""
			SELECT p FROM PlayerEntity p
			WHERE p.nameKo LIKE CONCAT(:prefix, '%')
			ORDER BY p.active DESC, p.nameKo ASC
			""")
	List<PlayerEntity> searchByNameKoPrefix(@Param("prefix") String prefix, Pageable pageable);

	@Query("""
			SELECT p FROM PlayerEntity p
			WHERE p.nameChosung LIKE CONCAT(:prefix, '%')
			ORDER BY p.active DESC, p.nameKo ASC
			""")
	List<PlayerEntity> searchByChosungPrefix(@Param("prefix") String prefix, Pageable pageable);
}
