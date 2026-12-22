package com.gomets.ingestion.parser;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import com.gomets.analytics.service.dto.StatcastPitchRecord;
import com.gomets.ingestion.parser.StatcastPitchCsvParser.ParseResult;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StatcastPitchCsvParserTest {

	@Test
	void parsesReal2025GoldenCsvWithQuotedCommasDeterministicRoundingAndAutomatedCalls() throws IOException {
		ParseResult result = StatcastPitchCsvParser.parse(readGolden("statcast_2025_sample.csv"));

		assertThat(result.skippedRows()).isZero();
		assertThat(result.pitches()).hasSize(5);

		StatcastPitchRecord forceOut = result.pitches().get(0);
		assertThat(forceOut.gameDate()).isEqualTo(LocalDate.of(2025, 7, 6));
		assertThat(forceOut.gamePk()).isEqualTo(777214);
		assertThat(forceOut.atBatNumber()).isEqualTo((short) 47);
		assertThat(forceOut.pitchNumber()).isEqualTo((byte) 4);
		assertThat(forceOut.batterId()).isEqualTo(672569L);
		assertThat(forceOut.pitcherId()).isEqualTo(592332L);
		assertThat(forceOut.pitchType()).isEqualTo("FS");
		assertThat(forceOut.pitchCallType()).isEqualTo("X");
		assertThat(forceOut.events()).isEqualTo("force_out");
		assertThat(forceOut.deltaRunExp()).isEqualByComparingTo(new BigDecimal("-0.2810"));
		assertThat(forceOut.batSpeed()).isEqualByComparingTo(new BigDecimal("66.10"));
		assertThat(forceOut.swingLength()).isEqualByComparingTo(new BigDecimal("7.60"));

		// estimated_woba_using_speedangle=0.722289 -> 0.7223 (HALF_UP)
		StatcastPitchRecord hbp = result.pitches().get(1);
		assertThat(hbp.description()).isEqualTo("hit_by_pitch");
		assertThat(hbp.estimatedWoba()).isEqualByComparingTo(new BigDecimal("0.7223"));
		assertThat(hbp.batSpeed()).isNull();
		assertThat(hbp.swingLength()).isNull();

		// Barrel HR with 17-char float 0.870153846153846 -> 0.8702 (HALF_UP)
		StatcastPitchRecord hr = result.pitches().get(2);
		assertThat(hr.events()).isEqualTo("home_run");
		assertThat(hr.launchSpeedAngle()).isEqualTo((byte) 6);
		assertThat(hr.estimatedWoba()).isEqualByComparingTo(new BigDecimal("0.8702"));
		assertThat(hr.batSpeed()).isEqualByComparingTo(new BigDecimal("79.80"));
		assertThat(hr.deltaRunExp()).isEqualByComparingTo(new BigDecimal("1.0690"));

		// Automated calls with NULL pitch_type MUST be preserved, not dropped
		StatcastPitchRecord autoBall = result.pitches().get(3);
		assertThat(autoBall.pitchType()).isNull();
		assertThat(autoBall.pitchCallType()).isEqualTo("B");
		assertThat(autoBall.description()).isEqualTo("automatic_ball");
		assertThat(autoBall.events()).isEqualTo("intent_walk");
		assertThat(autoBall.deltaRunExp()).isNull();

		StatcastPitchRecord autoStrike = result.pitches().get(4);
		assertThat(autoStrike.pitchType()).isNull();
		assertThat(autoStrike.pitchCallType()).isEqualTo("S");
		assertThat(autoStrike.description()).isEqualTo("automatic_strike");
		assertThat(autoStrike.events()).isEqualTo("strikeout");
	}

	@Test
	void keepsBatSpeedAndSwingLengthNullForPreMid2023GoldenCsv() throws IOException {
		ParseResult result = StatcastPitchCsvParser.parse(readGolden("statcast_2022_sample.csv"));

		assertThat(result.skippedRows()).isZero();
		assertThat(result.pitches()).hasSize(3);
		assertThat(result.pitches()).allSatisfy(p -> {
			assertThat(p.gameYear()).isEqualTo((short) 2022);
			assertThat(p.batterId()).isEqualTo(592450L);
			assertThat(p.batSpeed()).isNull();
			assertThat(p.swingLength()).isNull();
		});
	}

	@Test
	void mapsByHeaderNameRegardlessOfColumnOrderAndSkipsMalformedPrimaryKeys() {
		String csv = "\uFEFFswing_length,bat_speed,delta_run_exp,iso_value,babip_value,woba_denom,woba_value,"
				+ "estimated_woba_using_speedangle,estimated_slg_using_speedangle,estimated_ba_using_speedangle,"
				+ "launch_speed_angle,hit_distance_sc,launch_angle,launch_speed,bb_type,events,description,type,"
				+ "zone,inning,outs_when_up,strikes,balls,release_spin_rate,release_speed,pitch_name,pitch_type,"
				+ "p_throws,stand,pitcher,batter,game_type,game_year,pitch_number,at_bat_number,game_pk,game_date\r\n"
				+ "7.2,71.5,0.12345,1,1,1,0.9,0.691497,0.8888,0.4567,6,410,27,108.5,fly_ball,home_run,hit_into_play,X,"
				+ "5,9,2,1,3,2450,96.4,4-Seam Fastball,FF,R,L,608337,808982,R,2025,4,70,777245,2025-07-04\r\n"
				+ ",,,,,,,,,,,,,,,,,,,,,,,,,,,,L,608337,808982,R,2025,4,70,bad-pk,2025-07-04\r\n"
				+ ",,,,,,,,,,,,,,,,,,,,,,,,,,,,L,608337,,R,2025,4,70,777245,2025-07-04\r\n"
				+ ",,,,,,,,,,,,,,,,,,,,,,,,,,,,L,608337,808982,R,2025,4,70,777245,not-a-date\r\n\r\n";

		ParseResult result = StatcastPitchCsvParser.parse(csv);

		assertThat(result.skippedRows()).isEqualTo(3);
		assertThat(result.pitches()).hasSize(1);
		StatcastPitchRecord p = result.pitches().getFirst();
		assertThat(p.batterId()).isEqualTo(808982L);
		assertThat(p.pitcherId()).isEqualTo(608337L);
		assertThat(p.estimatedWoba()).isEqualByComparingTo(new BigDecimal("0.6915"));
		assertThat(p.deltaRunExp()).isEqualByComparingTo(new BigDecimal("0.1235"));
	}

	@Test
	void failsFastWhenRequiredHeaderIsMissingAndHandlesEmptyCsv() {
		assertThat(StatcastPitchCsvParser.parse("")).isEqualTo(new ParseResult(List.of(), 0));
		assertThatThrownBy(() -> StatcastPitchCsvParser.parse("game_date,game_pk\n2025-07-04,777245\n"))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("at_bat_number");
	}

	@Test
	void toleratesMalformedOptionalNumericCellsAsNullWithoutDroppingPitch() {
		String csv = "game_date,game_pk,at_bat_number,pitch_number,game_year,game_type,batter,pitcher,stand,p_throws,"
				+ "pitch_type,pitch_name,release_speed,release_spin_rate,balls,strikes,outs_when_up,inning,zone,type,"
				+ "description,events,bb_type,launch_speed,launch_angle,hit_distance_sc,launch_speed_angle,"
				+ "estimated_ba_using_speedangle,estimated_slg_using_speedangle,estimated_woba_using_speedangle,"
				+ "woba_value,woba_denom,babip_value,iso_value,delta_run_exp,bat_speed,swing_length\n"
				+ "2025-07-04,777245,10,2,2025,R,808982,608337,L,R,FF,4-Seam Fastball,NA,bad,0,1,0,1,5,S,"
				+ "called_strike,,,null,,NA,,bad,NA,null,NA,,bad,,NA,null,bad\n";

		ParseResult result = StatcastPitchCsvParser.parse(csv);

		assertThat(result.skippedRows()).isZero();
		assertThat(result.pitches()).hasSize(1);
		StatcastPitchRecord p = result.pitches().getFirst();
		assertThat(p.releaseSpeed()).isNull();
		assertThat(p.releaseSpinRate()).isNull();
		assertThat(p.estimatedWoba()).isNull();
		assertThat(p.batSpeed()).isNull();
		assertThat(p.swingLength()).isNull();
	}

	private static String readGolden(String name) throws IOException {
		ClassPathResource resource = new ClassPathResource("golden/" + name);
		try (InputStream is = resource.getInputStream()) {
			return new String(is.readAllBytes(), StandardCharsets.UTF_8);
		}
	}
}
