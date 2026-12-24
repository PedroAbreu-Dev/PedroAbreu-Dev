# Pedro Abreu · Android developer

Android developer at **Banco Inter**. I work with Kotlin, Jetpack Compose and coroutines. My background includes building payment flows for point-of-sale terminals.

## [Checkout Replay](https://github.com/PedroAbreu-Dev/PedroAbreu-Dev/tree/main/lab/checkout-replay)

**Can Grok find the Android lifecycle bug that causes a duplicate receipt?**

In this personal Kotlin/JVM project, Grok proposes sequences of synthetic payment events. A local runner checks them against three deliberately faulty implementations.

The first six cases exposed **2 of 3 faults**. In a new chat, a hint about combining callback redelivery with screen recreation led to a suite that exposed **all three**.

[![One approval is delivered again after Activity recreation. A screen-local flag causes a second receipt.](https://raw.githubusercontent.com/PedroAbreu-Dev/PedroAbreu-Dev/main/lab/checkout-replay/docs/replay.svg)](https://github.com/PedroAbreu-Dev/PedroAbreu-Dev/tree/main/lab/checkout-replay)

[See the two Grok runs](https://github.com/PedroAbreu-Dev/PedroAbreu-Dev/tree/main/lab/checkout-replay/runs/2026-12-24) · [Run the demo](https://github.com/PedroAbreu-Dev/PedroAbreu-Dev/tree/main/lab/checkout-replay#run-it-locally) · [Read the Kotlin reducer](https://github.com/PedroAbreu-Dev/PedroAbreu-Dev/blob/main/lab/checkout-replay/src/main/kotlin/Checkout.kt) · [Try the Grok prompt](https://github.com/PedroAbreu-Dev/PedroAbreu-Dev/blob/main/lab/checkout-replay/docs/prompt.md)

## Android experience

- **Payments** · Pix, card transactions and split payments on Android terminals.
- **UI** · Migrating XML screens to Jetpack Compose and modeling UI state with Flow.
- **Architecture** · Modular Android apps, local persistence with Room and API clients with Retrofit.
