# Language Delta Notebook — Java vs C++

Running notes on where my C++ instincts mislead me in Java. Updated as I hit
each one for real.

- **Memory is not mine to manage.** There is no `delete`, no destructor, and no
  RAII. `finally` and try-with-resources exist precisely because Java has no
  deterministic destruction — a file handle or socket closes when I say so, not
  when the object leaves scope. The GC handles memory; it does not handle any
  other resource.

- **Everything non-primitive is a reference, and there is no pass-by-reference.**
  `void f(Foo x)` copies the *reference*, so mutating `x`'s fields is visible to
  the caller but reassigning `x` is not. C++'s `Foo&` versus `Foo*` versus `Foo`
  distinction collapses into one behaviour, which makes it easy to write a
  `swap(a, b)` that silently does nothing.

- **No header files, and the build is package-driven.** The directory path must
  match the package (`num/ic/sad/hello/` ↔ `package num.ic.sad.hello;`) or Maven
  will not find the class. There is no separate declaration to keep in sync, but
  also no way to place a file wherever I like.

- **Checked exceptions are part of the method signature.** C++ effectively
  abandoned `throw()` specifications; Java enforces them. A method that throws
  `IOException` forces every caller to either catch it or declare it, which
  changes how deep in the call stack I am willing to do I/O.

- **Generics are erased, templates are not.** `List<String>` and `List<Integer>`
  are the same class at runtime, so there is no `new T[]`, no specialisation, and
  no compile-time arithmetic. A C++ template is a code generator; a Java generic
  is a compile-time check that is thrown away afterwards.

- **Annotations carry real runtime behaviour.** `@RestController` and
  `@GetMapping` are not comments or macros — Spring scans for them at startup and
  wires objects accordingly. The closest C++ analogue would be a registration
  macro, but here the framework, not the preprocessor, does the work. This is why
  a misplaced package breaks component scanning even though the code compiles.
