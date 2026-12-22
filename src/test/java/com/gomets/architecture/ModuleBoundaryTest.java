package com.gomets.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(packages = "com.gomets", importOptions = ImportOption.DoNotIncludeTests.class)
class ModuleBoundaryTest {

	private static final String[] DOMAIN_MODULES = {
			"..player..", "..savant..", "..contract..", "..ingestion..", "..analytics.."
	};

	@ArchTest
	static final ArchRule modules_must_be_free_of_cycles = slices()
			.matching("com.gomets.(*)..")
			.should().beFreeOfCycles()
			.allowEmptyShould(true);

	@ArchTest
	static final ArchRule common_must_not_depend_on_domain_modules = noClasses()
			.that().resideInAPackage("..common..")
			.should().dependOnClassesThat()
			.resideInAnyPackage(DOMAIN_MODULES)
			.allowEmptyShould(true);

	@ArchTest
	static final ArchRule domain_modules_must_not_depend_on_root_application = noClasses()
			.that().resideInAnyPackage(DOMAIN_MODULES)
			.should().dependOnClassesThat()
			.resideInAPackage("com.gomets")
			.allowEmptyShould(true);

	@ArchTest
	static final ArchRule web_must_not_depend_on_persistence = noClasses()
			.that().resideInAPackage("..web..")
			.should().dependOnClassesThat()
			.resideInAPackage("..persistence..")
			.allowEmptyShould(true);

	@ArchTest
	static final ArchRule player_must_not_depend_on_other_modules_persistence = noClasses()
			.that().resideInAPackage("com.gomets.player..")
			.should().dependOnClassesThat()
			.resideInAnyPackage("..savant.persistence..", "..contract.persistence..", "..ingestion.persistence..", "..analytics.persistence..")
			.allowEmptyShould(true);

	@ArchTest
	static final ArchRule savant_must_not_depend_on_other_modules_persistence = noClasses()
			.that().resideInAPackage("com.gomets.savant..")
			.should().dependOnClassesThat()
			.resideInAnyPackage("..player.persistence..", "..contract.persistence..", "..ingestion.persistence..", "..analytics.persistence..")
			.allowEmptyShould(true);

	@ArchTest
	static final ArchRule contract_must_not_depend_on_other_modules_persistence = noClasses()
			.that().resideInAPackage("com.gomets.contract..")
			.should().dependOnClassesThat()
			.resideInAnyPackage("..player.persistence..", "..savant.persistence..", "..ingestion.persistence..", "..analytics.persistence..")
			.allowEmptyShould(true);

	@ArchTest
	static final ArchRule analytics_must_not_depend_on_other_modules_persistence = noClasses()
			.that().resideInAPackage("com.gomets.analytics..")
			.should().dependOnClassesThat()
			.resideInAnyPackage("..player.persistence..", "..savant.persistence..", "..contract.persistence..", "..ingestion.persistence..")
			.allowEmptyShould(true);

	@ArchTest
	static final ArchRule ingestion_must_not_depend_on_other_modules_persistence = noClasses()
			.that().resideInAPackage("com.gomets.ingestion..")
			.should().dependOnClassesThat()
			.resideInAnyPackage("..player.persistence..", "..savant.persistence..", "..contract.persistence..", "..analytics.persistence..")
			.allowEmptyShould(true);
}
