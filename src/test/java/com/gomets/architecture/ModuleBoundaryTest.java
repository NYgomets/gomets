package com.gomets.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(packages = "com.gomets", importOptions = ImportOption.DoNotIncludeTests.class)
class ModuleBoundaryTest {

	@ArchTest
	static final ArchRule modules_must_be_free_of_cycles = slices()
			.matching("com.gomets.(*)..")
			.should().beFreeOfCycles()
			.allowEmptyShould(true);

	@ArchTest
	static final ArchRule common_must_not_depend_on_domain_modules = noClasses()
			.that().resideInAPackage("..common..")
			.should().dependOnClassesThat()
			.resideInAnyPackage("..player..", "..contract..", "..ingestion..", "..analytics..")
			.allowEmptyShould(true);

	@ArchTest
	static final ArchRule domain_modules_must_not_depend_on_root_application = noClasses()
			.that().resideInAnyPackage("..player..", "..contract..", "..ingestion..", "..analytics..")
			.should().dependOnClassesThat()
			.resideInAPackage("com.gomets")
			.allowEmptyShould(true);
}
