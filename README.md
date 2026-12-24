# Pedro Abreu · Android developer

I build Android apps for payments and point-of-sale terminals in Brazil. I work with Kotlin, Jetpack Compose and Coroutines, with a focus on what happens when a payment outlives the screen that started it.

## [Checkout Replay](https://github.com/PedroAbreu-Dev/PedroAbreu-Dev/tree/main/lab/checkout-replay)

**Can Grok find a sequence of Android events that prints a receipt twice?**

This Kotlin/JVM experiment lets Grok propose test cases. A local runner checks each case against three deliberately faulty implementations and reduces failures to short, reproducible steps.

[![One approval is delivered again after Activity recreation. A screen-local flag causes a second receipt.](https://raw.githubusercontent.com/PedroAbreu-Dev/PedroAbreu-Dev/main/lab/checkout-replay/docs/replay.svg)](https://github.com/PedroAbreu-Dev/PedroAbreu-Dev/tree/main/lab/checkout-replay)

[Run the demo](https://github.com/PedroAbreu-Dev/PedroAbreu-Dev/tree/main/lab/checkout-replay#run-it-locally) · [Read the Kotlin reducer](https://github.com/PedroAbreu-Dev/PedroAbreu-Dev/blob/main/lab/checkout-replay/src/main/kotlin/Checkout.kt) · [Try the Grok prompt](https://github.com/PedroAbreu-Dev/PedroAbreu-Dev/blob/main/lab/checkout-replay/docs/prompt.md)

## Android work

- **Payments** · Pix, card transactions and split payments on Android terminals.
- **UI** · Migrating XML screens to Jetpack Compose and modeling UI state with Flow.
- **Architecture** · Modular Android apps, local persistence with Room and API clients with Retrofit.
