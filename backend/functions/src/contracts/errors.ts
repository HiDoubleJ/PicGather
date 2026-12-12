// contracts/ 파서가 공통으로 던지는 오류. 스키마 위반 입력을 거부할 때 쓴다.
export class ContractError extends Error {
  constructor(message: string) {
    super(message);
    this.name = "ContractError";
  }
}
