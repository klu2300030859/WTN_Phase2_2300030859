interface Person { name: string; describe(): string; }
class User implements Person {
  constructor(public name: string) {}
  describe(): string { return this.name; }
}
class Student extends User {
  constructor(name: string, public department: string, public marks: number) { super(name); }
  describe(): string { return `${this.name} (${this.department}) - ${this.marks}: ${this.result()}`; }
  result(): string { if (this.marks >= 40) return "Pass"; return "Fail"; }
}
const students: Student[] = [new Student("Asha", "CSE", 82), new Student("Ravi", "ECE", 35)];
for (const s of students) console.log(s.describe());
