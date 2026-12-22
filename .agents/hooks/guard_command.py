import json
import re
import sys


DESTRUCTIVE_PATTERNS = [
    (re.compile(r"\bDROP\s+DATABASE\b", re.IGNORECASE), "데이터베이스 삭제(DROP DATABASE) 명령"),
    (re.compile(r"\bDROP\s+TABLE\b", re.IGNORECASE), "테이블 삭제(DROP TABLE) 명령"),
    (re.compile(r"\bTRUNCATE\s+(?:TABLE\s+)?\w+", re.IGNORECASE), "테이블 전체 비우기(TRUNCATE) 명령"),
    (re.compile(r"\bdocker\s+compose\s+down\b[^\r\n;&|]*(?:-v\b|--volumes\b)", re.IGNORECASE), "Docker 볼륨 삭제 동반 종료(down -v)"),
    (re.compile(r"\bdocker\s+volume\s+(?:rm|prune)\b", re.IGNORECASE), "Docker 볼륨 삭제(volume rm/prune)"),
    (re.compile(r"\bgit\s+push\b[^\r\n;&|]*(?:--force\b|-f\b)", re.IGNORECASE), "강제 푸시(git push --force)"),
    (re.compile(r"\bgit\s+reset\s+--hard\b", re.IGNORECASE), "작업 트리 강제 초기화(git reset --hard)"),
    (re.compile(r"\bgit\s+clean\b[^\r\n;&|]*-[a-z]*f", re.IGNORECASE), "추적되지 않은 파일 강제 삭제(git clean -f)"),
]


def main() -> None:
    try:
        sys.stdout.reconfigure(encoding="utf-8")
        raw = sys.stdin.read()
        payload = json.loads(raw) if raw.strip() else {}
    except Exception:
        print(json.dumps({"decision": "allow"}))
        return

    tool_call = payload.get("toolCall") or {}
    if tool_call.get("name") != "run_command":
        print(json.dumps({"decision": "allow"}))
        return

    args = tool_call.get("args") or {}
    command_line = args.get("CommandLine") or ""

    matched = [label for pattern, label in DESTRUCTIVE_PATTERNS if pattern.search(command_line)]
    if matched:
        reason = "위험 명령 감지 — 실행 전 확인 필요: " + ", ".join(matched)
        print(json.dumps({"decision": "force_ask", "reason": reason}, ensure_ascii=False))
        return

    print(json.dumps({"decision": "allow"}))


if __name__ == "__main__":
    main()
