/*
ThyBeat is an interface for representing beats, as used by the ThyBeatGraph class, in the form of simpler objects, like numbers, arrays or associations. It allows quick creation of ThyBeatGraphs through these objects.
It functions as a recursive structure, each ThyBeat containing a variable number of ThyBeats, which can be recursively created to any depth.
 * dur: duration of the ThyBeat. If its part of a div array, these durations are relative to the total div size.
 * divs: array of ThyBeats or convertable objects. The objects will be converted into more ThyBeats recursively when needed.
 * curve: curve which will be used when converting to envelope
 * recursionFunc: each ThyBeat can have different functions to multiply through its divs. There are a few default ones for basic functionality, but its possible to create a new one.
recursion funcs take in the parent ThyBeat and optional div index, and return an Object with which to create a new ThyBeat using .newFrom). Depth handling is done internally.

*/


ThyBeat {
	classvar <defaultRecursionFuncs, <defaultAttackVals;
	var <>dur, <divs, <attacks, <>curve, <recursionFunc;

	*initClass {
		Class.initClassTree(ThyBeatGraph);
		Class.initClassTree(Event);
		defaultRecursionFuncs = (
			simple: {2},
			ternary: {
				(divs: 3, recursionFunc: \simple)
			},
			cascade: {|parent|
				(divs: parent.numDivs, recursionFunc: \cascade)
			},
			rand1: {|parent|
				2.rrand(parent.numDivs * 2)
			},
			copy: {|parent|
				(dur: parent.dur, divs: parent.divs, curve: parent.curve, recursionFunc: \copy)
			}
		);
		defaultAttackVals = IdentityDictionary[
			1->#[1],
			2->#[1, 0.5],
			3->#[1, 0.5, 0.33],
			4->#[1, 0.25, 0.5, 0.175],
			5->#[1, 0.5, 0.25, 0.7, 0.33],
			6->#[1, 0.25, 0.5, 0.175, 0.33, 0.125]

		];
	}

	*new {|dur=1, divs=2, curve=\exp, recursionFunc=\simple, attacks=nil|
		var obj = super.new;

		obj.dur = dur;
		obj.curve = curve;
		obj.setRecursionFunc(recursionFunc);
		obj.divs = divs;
		obj.setAttacks(attacks);
		^obj;
    }

	*newFrom {|anObj, numDivs=0, dur=1, curve=\exp, recursionFunc=\simple| //
		// * anObj: Number, Array, Dictionary, or Association
		// * numDivs: for Number, if 0, anObj is divs. Else, anObj is dur.
		// * dur: default dur.
		// * curve: curve to be used, if desired
		// * recursionFunc: recursion func to use, if desired

		// seems to be the best way unless I figure out how to implement a default in case structures
		var divs;
		var category = [Number, Array, Dictionary, Association, ThyBeat].select({
			|item|
			anObj.isKindOf(item)
		})[0].asSymbol;


		^switch(category,
			\Number, {
				if (numDivs.asBoolean) {
					dur = anObj.abs;
					divs = numDivs.abs.ceil
				} {
					divs = anObj.abs.ceil
				};
				ThyBeat.new(dur, divs, curve, recursionFunc)
			},

			\Array, {
				divs = anObj.collect({|item|
					ThyBeat.newFrom(item, numDivs, dur, curve, recursionFunc)}
				);
				dur = divs.sum(_.dur);
				ThyBeat.new(dur, divs, curve, recursionFunc)
			},

			\Dictionary, {
				ThyBeat.new(
					dur: anObj.atFail(\dur, dur),
					divs: anObj.atFail(\divs, 2),
					curve: anObj.atFail(\curve, \exp),
					recursionFunc: anObj.atFail(\recursionFunc, \simple))
			},

			\Association, {
				ThyBeat.new(anObj.key, anObj.value, curve, recursionFunc)
			},
			\ThyBeat, {//obj is already a ThyBeat!
				anObj
			},

			{"Object % cannot be converted into a ThyBeat".format(anObj).throw}
		)


	}

	setRecursionFunc {|func|
		recursionFunc = if (func.isKindOf(Function)) {
			func
		} {
			defaultRecursionFuncs.atFail(func, {
				"% is not a valid default recursion function definition or key".format(func).throw})
		};

	}

	genSubBeats {|depth=0|
		divs = this.divs.collect({|item, idx|
			var newBeat = ThyBeat.newFrom(item,
				curve: this.curve,
				recursionFunc: this.recursionFunc);
			if (depth > 0) {
				newBeat.genSubBeats(depth-1);
				newBeat
			};
			newBeat
		});
	}

	getSubDivs {|numDivs|
		// Converts non zero Integer into an array of prototypes (Number, Array, Association, Dictionary)
		^numDivs.collect({|idx|
			this.recursionFunc.(this, idx)
		})
	}

	divs_ {|val|
		if (val.isKindOf(Array)) {
			divs = val;
		} {
			divs = this.getSubDivs(val)
		};
	}

	numDivs {
		^this.divs.size
	}

	size {
		^this.divs.size
	}

	setAttacks {|val, beatDecay=0.9|
		var newAttacks;
		if (val.isKindOf(Array)) {
			newAttacks = val.wrapExtend(this.numDivs);
		} {
			newAttacks = ThyBeat.defaultAttackVals.atFail(this.numDivs, {1!this.numDivs})
		};
		attacks = newAttacks.collect({|item, idx|
			item * beatDecay.pow(idx);
		})
	}

	asBeatGraph {|depth=3, floorLevel=0, floorOffset=0|
		var attacks, times, curve, data;
		this.genSubBeats(depth + 1);
		data = this.getBeatGraphData(depth, this.attacks).flatten(depth);
		attacks = data.collect(_.at(\attacks));
		times = data.collect(_.at(\times));
		curve = data.collect(_.at(\curve));
		^ThyBeatGraph(attacks, times, curve, this.numDivs, floorLevel, floorOffset);

	}

	getBeatGraphData {|depth=0, attackFactor|
		^this.divs.collect({|item, idx|
			if (depth<=0) {
				(
					attacks: item.attacks * attackFactor[idx],
					times: (item.dur/item.numDivs)!item.numDivs,
					curve: item.curve!item.numDivs
				);
			} {
				item.getBeatGraphData(depth-1, item.attacks * attackFactor[idx])
			}
		})

	}

	at {|idx|
		^this.divs[idx]
	}

}





