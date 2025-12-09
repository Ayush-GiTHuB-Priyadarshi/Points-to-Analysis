package test;

public class Test {
	protected Test f, next;

	// ==========================================
	// Phase 1 Public Testcases
	// ==========================================
	
	private static Test public_01() {
		Test a = new Test();
		// a: {new7}
		Test b = new Test();
		// a: {new7}, b: {new9}
		b.f = a;
		// a: {new7}, b: {new9}, new9.f: {new7}
		return a;
	}

	private static void public_02(int value) {
		Test a = new Test();
		// a: {new17}
		Test b = new Test();
		// a: {new17}, b: {new19}
		b.f = b;
		// a: {new17}, b: {new19}, new19.f: {new19}
		if(value <= 100) {
			// a: {new17}, b: {new19}, new19.f: {new19}
			b.f = a;
			// a: {new17}, b: {new19}, new19.f: {new17}
		}
		else {
			// a: {new17}, b: {new19}, new19.f: {new19}
			b.f = null;
			// a: {new17}, b: {new19}, new19.f: {null}
		}
		// a: {new17}, b: {new19}, new19.f: {null, new17}
	}

	private static void public_03(int value) {
		Test a = new Test();
		// a: {new37}
		Test b = new Test();
		// a: {new37}, b: {new39}
		Test c = new Test();
		// a: {new37}, b: {new39}, c: {new41}
		b.f = c;
		// a: {new37}, b: {new39}, c: {new41}, new39.f: {new41}
		while(value < 100) {
			// a: {new37}, b: {new39, new41, new47}, c: {new41}, new39.f: {new41, new47}, new41.f: {new47}, new47.f: {new47}
			b.f = new Test();
			// a: {new37}, b: {new39, new41, new47}, c: {new41}, new39.f: {new41, new47}, new41.f: {new47}, new47.f: {new47}
			b = b.f;
			// a: {new37}, b: {new41, new47}, c: {new41}, new39.f: {new41, new47}, new41.f: {new47}, new47.f: {new47}
			value += 1;
			// a: {new37}, b: {new41, new47}, c: {new41}, new39.f: {new41, new47}, new41.f: {new47}, new47.f: {new47}
		}
		// a: {new37}, b: {new39, new41, new47}, c: {new41}, new39.f: {new41, new47}, new41.f: {new47}, new47.f: {new47}
		c.f = b.f;
		// a: {new37}, b: {new39, new47}, c: {new41}, new39.f: {new41, new47}, new41.f: {new41, new47}
	}

	@SuppressWarnings("null")
	private static void public_04(int value) {
		Test a = null;
		// a: {null}
		Test b = new Test();
		// a: {null}, b: {new63}
		Test c = new Test();
		// a: {null}, b: {new63}, c: {new65}
		Test d = new Test();
		// a: {null}, b: {new63}, c: {new65}, d: {new67}
		b.f = null;
		// a: {null}, b: {new63}, c: {new65}, d: {new67}, new63.f: {null}
		c.f = d;
		// a: {null}, b: {new63}, c: {new65}, d: {new67}, new63.f: {null}, new65.f: {new67}
		if(value == 100) {
			// a: {null}, b: {new63}, c: {new65}, d: {new67}, new63.f: {null}, new65.f: {new67}
			a = b;
			// a: {new63}, b: {new63}, c: {new65}, d: {new67}, new63.f: {null}, new65.f: {new67}
		}
		else if (value == 200) {
			// a: {null}, b: {new63}, c: {new65}, d: {new67}, new63.f: {null}, new65.f: {new67}
			a = c;
			// a: {new65}, b: {new63}, c: {new65}, d: {new67}, new63.f: {null}, new65.f: {new67}
		}
		else {
			// a: {null}, b: {new63}, c: {new65}, d: {new67}, new63.f: {null}, new65.f: {new67}
			a = null;
			// a: {null}, b: {new63}, c: {new65}, d: {new67}, new63.f: {null}, new65.f: {new67}
		}
		// a: {null, new63, new65}, b: {new63}, c: {new65}, d: {new67}, new63.f: {null}, new65.f: {new67}

		Test m = a.f;
		// a: {null, new63, new65}, b: {new63}, c: {new65}, d: {new67}, new63.f: {null}, new65.f: {new67}, m: {null, new67}
		Test n = new Test();
		// a: {null, new63, new65}, b: {new63}, c: {new65}, d: {new67}, new63.f: {null}, new65.f: {new67}, m: {null, new67}, n: {new92}
		a.f = n;
		// a: {null, new63, new65}, b: {new63}, c: {new65}, d: {new67}, new63.f: {null, new92}, new65.f: {new67, new92}, m: {null, new67}, n: {new92}
		m = a.f;
		// a: {null, new63, new65}, b: {new63}, c: {new65}, d: {new67}, new63.f: {null, new92}, new65.f: {new67, new92}, m: {null, new67, new92}, n: {new92}
	}

	private static void public_05(int i) {
		int[] a = new int[3];
		// a: {new101}
		int[] b = new int[4];
		// a: {new101}, b: {new103}
		int[] c;
		// a: {new101}, b: {new103}
		if(i > 0) {
			// a: {new101}, b: {new103}
			c = a;
			// a: {new101}, b: {new103}, c: {new101}
		}
		else {
			// a: {new101}, b: {new103}
			c = b;
			// a: {new101}, b: {new103}, c: {new103}
		}
		// a: {new101}, b: {new103}, c: {new101, new103}
		c[0] = 1;
		// a: {new101}, b: {new103}, c: {new101, new103}
	}

	private static void public_06() {
		Test a = new Test();
		// a: {new123}
		Test b = a;
		// a: {new123}, b: {new123}
		Test c = new Test();
		// a: {new123}, b: {new123}, c: {new127}
		Test d;
		// a: {new123}, b: {new123}, c: {new127}
		if(a == b) {
			// a: {new123}, b: {new123}, c: {new127}
			d = a;
			// a: {new123}, b: {new123}, c: {new127}, d: {new123}
		}
		else {
			// a: {new123}, b: {new123}, c: {new127}
			d = c;
			// a: {new123}, b: {new123}, c: {new127}, d: {new127}
		}
		// a: {new123}, b: {new123}, c: {new127}, d: {new123, new127}
		d.f = b;
		// a: {new123}, b: {new123}, c: {new127}, d: {new123, new127}, new123.f: {new123}, new127.f: {new123}
	}

	private static void public_07(int i) {
		Test a = new Test();
		// a: {new147}
		Test b = new Test();
		// a: {new147}, b: {new149}
		Test c;
		// a: {new147}, b: {new149}
		if(i > 0) {
			// a: {new147}, b: {new149}
			b.f = a;
			// a: {new147}, b: {new149}, new149.f: {new147}
		}
		else {
			// a: {new147}, b: {new149}
			b.f = b;
			// a: {new147}, b: {new149}, new149.f: {new149}
		}
		// a: {new147}, b: {new149}, new149.f: {new147, new149}
		if(a == b.f) {
			// a: {new147}, b: {new149}, new149.f: {new147, new149}
			a.f = b.f;
			// a: {new147}, b: {new149}, new147.f: {new147, new149}, new149.f: {new147}
		}
		else {
			// a: {new147}, b: {new149}, new149.f: {new147, new149}
			a.f = b;
			// a: {new147}, b: {new149}, new147.f: {new149}, new149.f: {new147, new149}
		}
		// a: {new147}, b: {new149}, new147.f: {new147, new149}, new149.f: {new147, new149}
		c = a.f;
		// a: {new147}, b: {new149}, new147.f: {new147, new149}, new149.f: {new147, new149}, c: {new147, new149}
	}

	// ==========================================
	// Phase 1 Private Testcases (Added)
	// ==========================================

	private static void private_01(int len) {
		Test head = new Test();
		// head: {new5}
		Test prev = head;
		// head: {new5}, prev: {new5}
		Test curr = null;
		// head: {new5}, prev: {new5}, curr: {null}
		int i = 0;

		while (i < len) {
			// head: {new5}, prev: {new5, new15}, curr: {null, new15}, new5.next: {new15}, new15.next: {new15}
			curr = new Test();
			// head: {new5}, prev: {new5, new15}, curr: {new15}, new5.next: {new15}, new15.next: {new15}
			prev.next = curr;
			// head: {new5}, prev: {new5, new15}, curr: {new15}, new5.next: {new15}, new15.next: {new15}
			prev = curr;
			// head: {new5}, prev: {new15}, curr: {new15}, new5.next: {new15}, new15.next: {new15}
		}
		// head: {new5}, prev: {new5, new15}, curr: {null, new15}, new5.next: {new15}, new15.next: {new15}
		if (curr == head) {
			// bot
			head.next = null;
			// bot
		}
		// head: {new5}, prev: {new5, new15}, curr: {null, new15}, new5.next: {new15}, new15.next: {new15}
		if (prev == head) {
			// head: {new5}, prev: {new5}, curr: {null, new15}, new5.next: {new15}, new15.next: {new15}
			prev.next = null;
			// head: {new5}, prev: {new5}, curr: {null, new15}, new5.next: {null, new15}, new15.next: {new15}
		}
		else {
			// head: {new5}, prev: {new5, new15}, curr: {null, new15}, new5.next: {new15}, new15.next: {new15}
			Test t = new Test();
			// head: {new5}, prev: {new5, new15}, curr: {null, new15}, new5.next: {new15}, new15.next: {new15}, t: {new36}
			prev.next = t;
			// head: {new5}, prev: {new5, new15}, curr: {null, new15}, new5.next: {new15, new36}, new15.next: {new15, new36}, t: {new36}
		}
		// head: {new5}, prev: {new5, new15}, curr: {null, new15}, new5.next: {null, new15, new36}, new15.next: {new15, new36}
		Test a = prev.next;
		// head: {new5}, prev: {new5, new15}, curr: {null, new15}, new5.next: {null, new15, new36}, new15.next: {new15, new36}, a: {null, new15, new36}
	}

	private static void private_03(int i) {
		Test head = new Test();
		// head: {new86}
		Test prev = head;
		// head: {new86}, prev: {new86}
		Test curr = null;
		// head: {new86}, prev: {new86}, curr: {null}
		for (i=0; i<10; i++) {
			// head: {new86}, prev: {new86, new94}, curr: {null, new94}, new86.next: {new94}, new94.next: {new94}
			curr = new Test();
			// head: {new86}, prev: {new86, new94}, curr: {new94}, new86.next: {new94}, new94.next: {new94}
			prev.next = curr;
			// head: {new86}, prev: {new86, new94}, curr: {new94}, new86.next: {new94}, new94.next: {new94}
			prev = curr;
			// head: {new86}, prev: {new94}, curr: {new94}, new86.next: {new94}, new94.next: {new94}
		}
		// head: {new86}, prev: {new86, new94}, curr: {null, new94}, new86.next: {new94}, new94.next: {new94}
		Test a = prev.next;
		// head: {new86}, prev: {new86, new94}, curr: {null, new94}, new86.next: {new94}, new94.next: {new94}, a: {new94}
	}

	@SuppressWarnings("null")
	private static void private_04(int i) {
		Test start = new Test();
		// start: {new108}
		Test end = new Test();
		// start: {new108}, end: {new110}
		Test mid = null;
		// start: {new108}, end: {new110}, mid: {null}
		i = -5;
		// start: {new108}, end: {new110}, mid: {null}
		while(mid == null) {
			// start: {new108, new120}, end: {new110}, mid: {null}, new120.f: {new110}
			while(i < 0) {
				// start: {new108, new120}, end: {new110}, mid: {null, new120}, new120.f: {new110}
				start = new Test();
				// start: {new120}, end: {new110}, mid: {null, new120}, new120.f: {new110}
				mid = start;
				// start: {new120}, end: {new110}, mid: {new120}, new120.f: {new110}
			}
			// start: {new108, new120}, end: {new110}, mid: {null, new120}, new120.f: {new110}
			mid.f = end;
			// start: {new108, new120}, end: {new110}, mid: {null, new120}, new120.f: {new110}
		}
		// start: {new108, new120}, end: {new110}, mid: {null, new120}, new120.f: {new110}
		Test a = mid.f;
		// start: {new108, new120}, end: {new110}, mid: {null, new120}, new120.f: {new110}, a: {new110}
	}

	private static Test private_05(int i) {
		// Return Object
		Test a = new Test();
		// a: {new136}
		Test b = new Test();
		// a: {new136}, b: {new138}
		Test c = b;
		// a: {new136}, b: {new138}, c: {new138}
		if (a==c) {
			// bot
			c = new Test();
			// bot
		} else {
			// a: {new136}, b: {new138}, c: {new138}
			c = new Test();
			// a: {new136}, b: {new138}, c: {new148}
		}
		// a: {new136}, b: {new138}, c: {new148}
		Test d = c;
		// a: {new136}, b: {new138}, c: {new148}, d: {new148}
		return c;
	}

	public static void main(String[] args) {
		/* In case you need to run the main function in the Test class, use the command
		 *		mvn clean package exec:java@test -q
		 */
		System.out.println("Running Test");
		public_01();
		public_02(0);
		public_03(0);
		public_04(100);
		public_05(0);
		public_06();
		public_07(0);

		// Running Private Testcases
		private_01(10);
		private_03(0);
		private_04(0);
		private_05(0);

		System.out.println("Completed");
	}
}