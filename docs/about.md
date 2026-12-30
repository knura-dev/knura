# How Knura came to be

More than four years ago, I started playing around with NFC tags. I was fascinated by how
practical they were: one simple tap, and something happens. You could take a "dumb" lamp, add a
smart plug and a tag, and turn it on with a tap of your phone. But a typical NFC tag has no real
protection. Anyone can copy it, or replay the link it holds.

That led me to NTAG 424 DNA tags. Each one holds its own secret keys and produces a new, signed
code on every tap. A server can check that the tap came from the real tag and hasn't been used
before, which stops copies and replays.

The problem was the software. Using these tags meant working through dense datasheets and
low-level commands, and very little of it was friendly to normal people. I wanted to change that,
so I built Knura.

The biggest hurdle? I'm not a developer, just an IT guy who got into NFC tags.

I've worked in IT for almost 6 years now. I started on a tier 1 service desk, worked my way up to
management, and now I'm a support engineer for data streaming systems. I say all of this to say I
know enough Java, AWS, security, networking and project management to follow what's going on, but
I definitely could not have built this by hand on my own.

AI let me take those limited dev skills and build software that makes NTAG 424 DNA tags much
easier to program and use.

## AI and its limitations

While AI made it possible to develop Knura, there were a few problems I had to address with this
project:

- **Memory truncation:** in long sessions an agent's memory gets truncated, and it can lose track
  of what has been done.
- **Building without clear direction:** an agent's goal is to provide the outcome you ask for. How
  it gets there does not matter as much to it, which can lead to redundant code and security
  loopholes.
- **Can be confidently wrong:** it can be very sure of itself until you push back and ask for
  proof.
- **Cannot physically tap tags:** it can only "simulate" tag taps, so real-world testing was
  needed.
- **Tends to agree with you:** I had to ask it to be objective and provide both sides of a
  decision.

## My system

With those limits in mind, I looked into how experienced developers build with AI, and based my
setup on [this JavaScript Mastery video](https://www.youtube.com/watch?v=14RP8liACqo):

1. **Review context:** I keep a folder called "Context" that holds 6 documents the agent must
   review and work from. They define the workflow, code standards, architecture, project overview
   and UI/brand guidelines. (Thanks to the JavaScript Mastery channel on YouTube.)
2. **Plan before building:** nothing is ever built without it being outlined or mocked up first
   and reviewed.
3. **Small steps:** features are built piece by piece, which makes redundant code easier to catch.
4. **Security review:** besides the 300+ automated tests every pull request on the main repo runs
   through, a threat model based on industry standards such as STRIDE and OWASP was made. The code
   was audited against it, and fixes went in through batches of pull requests.
   [How Knura is built and checked](how-we-review.md) has the details.
5. **Community input:** Knura's core code is open source, so anyone can review it, spot what I
   missed and help improve it. For the parts that aren't open source, you can still report issues
   here on GitHub or on [r/Knura](https://www.reddit.com/r/Knura/).

## The goal: NFC taps you can trust

I built this first version to prove the idea works and provide a solid start. Good ole' Claude has
helped me get this far, but I don't want Knura to stay a one-person project. The goal is to get
more devs involved, keep improving it, and make Knura the go-to for signed NFC taps for IoT and
business.

If that sounds like you, here are some good ways to start:

- **Review the code.** Pick a part you know well and tell me what you'd do differently. The
  cryptography is where I'd most like experienced eyes.
- **Try it with a real tag** and report what breaks or confuses you.
- **Build something,** like a new connector or a fix. Start with the
  [contributing guide](../CONTRIBUTING.md).

You don't need to be an NFC expert. Questions and honest criticism are welcome too.

Zack

---

Knura is still alpha: see [Known limits](../README.md#known-limits). Found a security problem?
Please report it privately, as described in [SECURITY.md](../SECURITY.md).
